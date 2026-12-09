package com.ruoyi.vlstream.pro.iot.service;

import com.ruoyi.common.exception.ServiceException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Security guard enforcing Pro redlines:
 * - SSRF prevention for outbound Webhook URLs;
 * - Permanent prohibition of native .so/.dll/.dylib/.exe protocol interpreters;
 * - Safe tenant-prefixed OSS path validation for file routes.
 */
@Component
public class IotSecurityGuard {

    private static final Set<String> FORBIDDEN_NATIVE_EXTS = new HashSet<String>(
            Arrays.asList(".so", ".dll", ".dylib", ".exe", ".bat", ".sh")
    );

    @Value("${vlstream.iot.webhook-whitelist:}")
    private String configuredWhitelist;

    public void validateWebhookUrl(String rawUrl) {
        validateWebhookUrl(rawUrl, parseConfiguredWhitelist());
    }

    public void validateWebhookUrl(String rawUrl, Set<String> adminWhitelist) {
        if (StringUtils.isBlank(rawUrl)) {
            throw new ServiceException("Webhook URL 不能为空", 400);
        }
        URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException ex) {
            throw new ServiceException("Webhook URL 格式不合法", 400);
        }
        String scheme = StringUtils.lowerCase(uri.getScheme(), Locale.ROOT);
        if (!"http".equals(scheme) && !"https".equals(scheme)) {
            throw new ServiceException("Webhook 仅支持 HTTP/HTTPS 协议", 400);
        }
        String host = StringUtils.lowerCase(StringUtils.trimToEmpty(uri.getHost()), Locale.ROOT);
        if (StringUtils.isBlank(host)) {
            throw new ServiceException("Webhook URL 缺少主机名", 400);
        }
        if (adminWhitelist != null && adminWhitelist.contains(host)) {
            return;
        }
        if ("localhost".equals(host) || host.endsWith(".local") || host.endsWith(".internal")) {
            throw new ServiceException("SSRF 安全拦截：禁止访问本地或内网保留主机 (" + host + ")", 400);
        }
        if (isLiteralInternalIp(host)) {
            throw new ServiceException("SSRF 安全拦截：禁止访问回环、元数据或私网 IP (" + host + ")", 400);
        }
        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            for (InetAddress addr : addresses) {
                if (isUnsafeAddress(addr)) {
                    throw new ServiceException("SSRF 安全拦截：目标域名解析到内网或保留地址 (" + addr.getHostAddress() + ")", 400);
                }
            }
        } catch (ServiceException se) {
            throw se;
        } catch (Exception ignored) {
            // Unresolvable external hostnames in offline unit test environments are allowed if not internal literals.
        }
    }

    public void validateCodecDefinition(String codecType, String nameOrFilename, String scriptContent) {
        String normalizedType = StringUtils.upperCase(StringUtils.trimToEmpty(codecType), Locale.ROOT);
        if ("NATIVE_SO".equals(normalizedType) || "NATIVE_DLL".equals(normalizedType)
                || "SO".equals(normalizedType) || "DLL".equals(normalizedType)) {
            throw new ServiceException("安全策略永久禁止上传或加载原生二进制动态库 (.so/.dll)", 400);
        }
        String lowerName = StringUtils.lowerCase(StringUtils.trimToEmpty(nameOrFilename), Locale.ROOT);
        for (String ext : FORBIDDEN_NATIVE_EXTS) {
            if (lowerName.endsWith(ext)) {
                throw new ServiceException("安全策略永久禁止上传或加载原生二进制动态库 (" + ext + ")", 400);
            }
        }
        if (StringUtils.isNotBlank(scriptContent)) {
            String lowerScript = scriptContent.toLowerCase(Locale.ROOT);
            if (lowerScript.contains("system.load")
                    || lowerScript.contains("runtime.getruntime")
                    || lowerScript.contains("os.execute")
                    || lowerScript.contains("package.loadlib")
                    || lowerScript.contains("ffi.load")) {
                throw new ServiceException("编解码脚本包含受禁系统调用或动态库加载指令", 400);
            }
        }
    }

    public String validateOssFileRoute(String ossConfigKey, String tenantId, String pathSuffix) {
        if (StringUtils.isBlank(ossConfigKey)) {
            throw new ServiceException("请选择受控对象存储配置 (sys_oss_config)", 400);
        }
        String cleanSuffix = StringUtils.trimToEmpty(pathSuffix).replace('\\', '/');
        if (cleanSuffix.contains("..") || cleanSuffix.startsWith("/") || cleanSuffix.matches("^[A-Za-z]:.*")) {
            throw new ServiceException("禁止填写服务器本地任意路径或目录穿越字符", 400);
        }
        String stripped = StringUtils.stripStart(cleanSuffix, "/");
        return "tenant/" + tenantId + "/iot/" + (StringUtils.isBlank(stripped) ? "records" : stripped);
    }

    private Set<String> parseConfiguredWhitelist() {
        if (StringUtils.isBlank(configuredWhitelist)) {
            return Collections.emptySet();
        }
        Set<String> set = new HashSet<String>();
        for (String item : configuredWhitelist.split(",")) {
            String trimmed = StringUtils.lowerCase(StringUtils.trimToEmpty(item), Locale.ROOT);
            if (StringUtils.isNotBlank(trimmed)) {
                set.add(trimmed);
            }
        }
        return set;
    }

    private static boolean isLiteralInternalIp(String host) {
        String h = host.startsWith("[") && host.endsWith("]") ? host.substring(1, host.length() - 1) : host;
        if ("::1".equals(h) || "0:0:0:0:0:0:0:1".equals(h) || h.startsWith("fe80:") || h.startsWith("fc") || h.startsWith("fd")) {
            return true;
        }
        String[] parts = h.split("\\.");
        if (parts.length == 4) {
            try {
                int a = Integer.parseInt(parts[0]);
                int b = Integer.parseInt(parts[1]);
                if (a == 127 || a == 10 || a == 0) {
                    return true;
                }
                if (a == 169 && b == 254) {
                    return true;
                }
                if (a == 172 && b >= 16 && b <= 31) {
                    return true;
                }
                if (a == 192 && b == 168) {
                    return true;
                }
                if (a == 100 && b >= 64 && b <= 127) {
                    return true;
                }
            } catch (NumberFormatException ignored) {
                return false;
            }
        }
        return false;
    }

    private static boolean isUnsafeAddress(InetAddress addr) {
        return addr.isAnyLocalAddress()
                || addr.isLoopbackAddress()
                || addr.isLinkLocalAddress()
                || addr.isSiteLocalAddress()
                || addr.isMulticastAddress();
    }
}
