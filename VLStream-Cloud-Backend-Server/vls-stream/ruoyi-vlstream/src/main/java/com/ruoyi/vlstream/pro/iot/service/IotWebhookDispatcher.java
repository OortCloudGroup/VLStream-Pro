package com.ruoyi.vlstream.pro.iot.service;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.helper.TenantContextHolder;
import com.ruoyi.vlstream.pro.iot.entity.IotRouteRule;
import com.ruoyi.vlstream.pro.iot.entity.IotRuleAlarmLog;
import com.ruoyi.vlstream.pro.iot.mapper.IotRouteRuleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.PreDestroy;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Asynchronous outbound HTTP Webhook forwarder with SSRF re-validation and disabled redirect following.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IotWebhookDispatcher {

    @FunctionalInterface
    public interface HttpSender {
        int postJson(String url, String jsonBody, String secret) throws Exception;
    }

    private final IotRouteRuleMapper routeRuleMapper;
    private final IotSecurityGuard securityGuard;
    private HttpSender httpSender = IotWebhookDispatcher::defaultPostJson;

    private final ExecutorService executor = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "vls-iot-webhook");
        thread.setDaemon(true);
        return thread;
    });

    public void setHttpSender(HttpSender httpSender) {
        this.httpSender = httpSender == null ? IotWebhookDispatcher::defaultPostJson : httpSender;
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }

    public void dispatchTelemetryAsync(String tenantId, String productId, String deviceId,
                                       Map<String, Object> values, List<IotRuleAlarmLog> alarms) {
        if (StringUtils.isAnyBlank(tenantId, productId, deviceId) || values == null || values.isEmpty()) {
            return;
        }
        final Map<String, Object> valuesCopy = new LinkedHashMap<String, Object>(values);
        final List<IotRuleAlarmLog> alarmsCopy = alarms == null ? Collections.<IotRuleAlarmLog>emptyList() : alarms;
        executor.submit(() -> {
            String prevTenant = TenantContextHolder.getTenantId();
            TenantContextHolder.setTenantId(tenantId);
            try {
                dispatchTelemetrySync(tenantId, productId, deviceId, valuesCopy, alarmsCopy);
            } catch (Exception ex) {
                log.warn("Async IoT webhook dispatch error: productId={}, deviceId={}, err={}",
                        productId, deviceId, ex.getMessage());
            } finally {
                if (StringUtils.isBlank(prevTenant)) {
                    TenantContextHolder.clear();
                } else {
                    TenantContextHolder.setTenantId(prevTenant);
                }
            }
        });
    }

    public int dispatchTelemetrySync(String tenantId, String productId, String deviceId,
                                     Map<String, Object> values, List<IotRuleAlarmLog> alarms) {
        if (StringUtils.isAnyBlank(tenantId, productId, deviceId) || values == null || values.isEmpty()) {
            return 0;
        }
        List<IotRouteRule> rules = routeRuleMapper.selectList(new LambdaQueryWrapper<IotRouteRule>()
                .eq(IotRouteRule::getTenantId, tenantId)
                .eq(IotRouteRule::getProductId, productId)
                .eq(IotRouteRule::getRouteType, "API_WEBHOOK")
                .eq(IotRouteRule::getEnabled, 1)
                .eq(IotRouteRule::getDelFlag, "0"));
        if (rules == null || rules.isEmpty()) {
            return 0;
        }

        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("event", alarms != null && !alarms.isEmpty() ? "iot.alarm_and_telemetry" : "iot.telemetry");
        body.put("tenantId", tenantId);
        body.put("productId", productId);
        body.put("deviceId", deviceId);
        body.put("timestamp", Instant.now().toString());
        body.put("data", values);
        body.put("alarms", alarms == null ? Collections.emptyList() : alarms);
        String jsonBody = JSONUtil.toJsonStr(body);

        int delivered = 0;
        for (IotRouteRule rule : rules) {
            if (StringUtils.isBlank(rule.getConfigJson())) {
                continue;
            }
            JSONObject cfg = JSONUtil.parseObj(rule.getConfigJson());
            String url = cfg.getStr("url");
            String secret = cfg.getStr("secret");
            try {
                securityGuard.validateWebhookUrl(url);
                int status = httpSender.postJson(url.trim(), jsonBody, secret);
                if (status >= 200 && status < 300) {
                    delivered++;
                } else {
                    log.warn("Webhook route returned non-2xx: ruleId={}, status={}", rule.getId(), status);
                }
            } catch (ServiceException secEx) {
                log.warn("Webhook dispatch blocked by SSRF guard: ruleId={}, err={}", rule.getId(), secEx.getMessage());
            } catch (Exception ex) {
                log.warn("Webhook HTTP POST failed: ruleId={}, url={}, err={}", rule.getId(), url, ex.getMessage());
            }
        }
        return delivered;
    }

    private static int defaultPostJson(String targetUrl, String jsonBody, String secret) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(targetUrl).openConnection();
        try {
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(5000);
            conn.setInstanceFollowRedirects(false);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            if (StringUtils.isNotBlank(secret)) {
                conn.setRequestProperty("X-VLS-Webhook-Secret", secret.trim());
            }
            byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bytes);
            }
            return conn.getResponseCode();
        } finally {
            conn.disconnect();
        }
    }
}
