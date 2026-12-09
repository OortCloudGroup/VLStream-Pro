package com.ruoyi.vlstream.pro.mall.service;

import com.ruoyi.common.helper.TenantContextHolder;
import com.ruoyi.vlstream.pro.mall.entity.VlsDeviceEntitlement;
import com.ruoyi.vlstream.pro.mall.mapper.VlsDeviceEntitlementMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

/**
 * Daily entitlement lifecycle state-machine job (Asia/Shanghai).
 * Transitions: TRIAL/ACTIVE -> EXPIRING_SOON (<= 7d) -> GRACE_PERIOD (0..3d past) -> EXPIRED (> 3d past).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EntitlementExpiryJob {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final VlsDeviceEntitlementMapper entitlementMapper;

    @Scheduled(cron = "0 15 0 * * ?", zone = "Asia/Shanghai")
    public void sweepDaily() {
        int updated = refreshStatuses(LocalDateTime.now(ZONE));
        if (updated > 0) {
            log.info("Entitlement expiry sweep updated {} license statuses", updated);
        }
    }

    public int refreshStatuses(LocalDateTime now) {
        List<VlsDeviceEntitlement> candidates = entitlementMapper.selectSweepCandidatesUnscoped();
        if (candidates == null || candidates.isEmpty()) {
            return 0;
        }
        Date nowDate = Date.from(now.atZone(ZONE).toInstant());
        Date expiringCutoff = Date.from(now.plusDays(7).atZone(ZONE).toInstant());
        Date graceCutoff = Date.from(now.minusDays(3).atZone(ZONE).toInstant());

        int updated = 0;
        for (VlsDeviceEntitlement ent : candidates) {
            if (ent.getExpiresAt() == null) {
                continue;
            }
            String nextStatus = computeNextStatus(ent.getStatus(), ent.getExpiresAt(), nowDate, expiringCutoff, graceCutoff);
            if (!StringUtils.equals(nextStatus, ent.getStatus())) {
                String prevTenant = TenantContextHolder.getTenantId();
                TenantContextHolder.setTenantId(ent.getTenantId());
                try {
                    ent.setStatus(nextStatus);
                    ent.setUpdateTime(nowDate);
                    entitlementMapper.updateById(ent);
                    updated++;
                } finally {
                    if (StringUtils.isBlank(prevTenant)) {
                        TenantContextHolder.clear();
                    } else {
                        TenantContextHolder.setTenantId(prevTenant);
                    }
                }
            }
        }
        return updated;
    }

    public static String computeNextStatus(String currentStatus, Date expiresAt,
                                           Date now, Date expiringCutoff, Date graceCutoff) {
        if (expiresAt.before(graceCutoff)) {
            return "EXPIRED";
        }
        if (expiresAt.before(now)) {
            return "GRACE_PERIOD";
        }
        if (!expiresAt.after(expiringCutoff)) {
            return "EXPIRING_SOON";
        }
        return "TRIAL".equalsIgnoreCase(currentStatus) ? "TRIAL" : "ACTIVE";
    }
}
