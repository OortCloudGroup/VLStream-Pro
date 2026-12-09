package com.ruoyi.vlstream.pro.mall.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.vlstream.pro.common.ProAuthContext;
import com.ruoyi.vlstream.pro.mall.entity.VlsDeviceEntitlement;
import com.ruoyi.vlstream.pro.mall.mapper.VlsDeviceEntitlementMapper;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Manages device cloud-storage entitlements, real storage KPIs, and recording entitlement enforcement.
 */
@Service
@RequiredArgsConstructor
public class DeviceEntitlementService {

    private static final Set<String> VALID_ACTIVE_STATUSES = new HashSet<String>(
            Arrays.asList("TRIAL", "ACTIVE", "EXPIRING_SOON", "GRACE_PERIOD")
    );

    private final VlsDeviceEntitlementMapper entitlementMapper;
    private final JdbcTemplate jdbcTemplate;

    @Value("${vlstream.mall.enforce-recording-entitlement:false}")
    private boolean enforceRecordingEntitlement;

    public Map<String, Object> getCloudStorageSummary() {
        String tenantId = ProAuthContext.requireTenantId();
        List<VlsDeviceEntitlement> list = entitlementMapper.selectList(
                new LambdaQueryWrapper<VlsDeviceEntitlement>()
                        .eq(VlsDeviceEntitlement::getTenantId, tenantId)
                        .eq(VlsDeviceEntitlement::getCategory, "CLOUD_STORAGE"));

        Set<String> activatedDevices = new HashSet<String>();
        long activeCount = 0L;
        long expiringSoonCount = 0L;
        if (list != null) {
            for (VlsDeviceEntitlement ent : list) {
                if (StringUtils.isNotBlank(ent.getDeviceId()) && !"SUSPENDED".equalsIgnoreCase(ent.getStatus())
                        && !"EXPIRED".equalsIgnoreCase(ent.getStatus())) {
                    activatedDevices.add(ent.getDeviceId());
                }
                if ("ACTIVE".equalsIgnoreCase(ent.getStatus()) || "TRIAL".equalsIgnoreCase(ent.getStatus())) {
                    activeCount++;
                } else if ("EXPIRING_SOON".equalsIgnoreCase(ent.getStatus())) {
                    expiringSoonCount++;
                    activeCount++;
                }
            }
        }

        long totalStorageBytes = queryRecordedStorageBytes(tenantId);

        Map<String, Object> summary = new LinkedHashMap<String, Object>();
        summary.put("activatedDeviceCount", activatedDevices.size());
        summary.put("activeServiceCount", activeCount);
        summary.put("expiringSoonCount", expiringSoonCount);
        summary.put("totalStorageBytes", totalStorageBytes);
        return summary;
    }

    public List<VlsDeviceEntitlement> listCloudStorageEntitlements(String keyword, String region, String status) {
        String tenantId = ProAuthContext.requireTenantId();
        LambdaQueryWrapper<VlsDeviceEntitlement> query = new LambdaQueryWrapper<VlsDeviceEntitlement>()
                .eq(VlsDeviceEntitlement::getTenantId, tenantId)
                .eq(VlsDeviceEntitlement::getCategory, "CLOUD_STORAGE");
        if (StringUtils.isNotBlank(status)) {
            query.eq(VlsDeviceEntitlement::getStatus, status.trim().toUpperCase());
        }
        if (StringUtils.isNotBlank(region)) {
            query.like(VlsDeviceEntitlement::getRegionName, region.trim());
        }
        if (StringUtils.isNotBlank(keyword)) {
            String kw = keyword.trim();
            query.and(w -> w.like(VlsDeviceEntitlement::getDeviceName, kw)
                    .or().like(VlsDeviceEntitlement::getDeviceId, kw)
                    .or().like(VlsDeviceEntitlement::getLicenseCode, kw));
        }
        query.orderByDesc(VlsDeviceEntitlement::getCreateTime);
        List<VlsDeviceEntitlement> result = entitlementMapper.selectList(query);
        return result == null ? Collections.<VlsDeviceEntitlement>emptyList() : result;
    }

    @Transactional(rollbackFor = Exception.class)
    public VlsDeviceEntitlement bindDevice(String entitlementId, String deviceId, String deviceName, String regionName) {
        String tenantId = ProAuthContext.requireTenantId();
        VlsDeviceEntitlement ent = requireOwnedEntitlement(entitlementId, tenantId);
        if (StringUtils.isBlank(deviceId)) {
            throw new ServiceException("请选择要绑定的设备", 400);
        }
        ent.setDeviceId(deviceId.trim());
        ent.setDeviceName(StringUtils.defaultIfBlank(deviceName, deviceId.trim()));
        ent.setRegionName(regionName);
        ent.setUpdateTime(new Date());
        entitlementMapper.updateById(ent);
        return ent;
    }

    @Transactional(rollbackFor = Exception.class)
    public VlsDeviceEntitlement updateStatus(String entitlementId, String status) {
        String tenantId = ProAuthContext.requireTenantId();
        VlsDeviceEntitlement ent = requireOwnedEntitlement(entitlementId, tenantId);
        String next = StringUtils.upperCase(StringUtils.trimToEmpty(status));
        if (!"ACTIVE".equals(next) && !"SUSPENDED".equals(next)) {
            throw new ServiceException("仅支持启用 (ACTIVE) 或停用 (SUSPENDED) 状态切换", 400);
        }
        if ("ACTIVE".equals(next) && ent.getExpiresAt() != null && ent.getExpiresAt().before(new Date())) {
            throw new ServiceException("该 License 已过期，请先续费后再启用", 400);
        }
        ent.setStatus(next);
        ent.setUpdateTime(new Date());
        entitlementMapper.updateById(ent);
        return ent;
    }

    @Transactional(rollbackFor = Exception.class)
    public VlsDeviceEntitlement renew(String entitlementId, int extraDays) {
        String tenantId = ProAuthContext.requireTenantId();
        VlsDeviceEntitlement ent = requireOwnedEntitlement(entitlementId, tenantId);
        int days = Math.max(1, Math.min(extraDays <= 0 ? 30 : extraDays, 3650));
        Date now = new Date();
        Date base = ent.getExpiresAt() != null && ent.getExpiresAt().after(now) ? ent.getExpiresAt() : now;
        ent.setExpiresAt(Date.from(base.toInstant().plus(days, ChronoUnit.DAYS)));
        ent.setStatus("ACTIVE");
        ent.setUpdateTime(now);
        entitlementMapper.updateById(ent);
        return ent;
    }

    public boolean hasActiveCloudStorageEntitlement(String tenantId, String deviceId) {
        if (StringUtils.isAnyBlank(tenantId, deviceId)) {
            return false;
        }
        VlsDeviceEntitlement ent = entitlementMapper.selectActiveForDevice(tenantId, "CLOUD_STORAGE", deviceId);
        if (ent == null || !VALID_ACTIVE_STATUSES.contains(ent.getStatus())) {
            return false;
        }
        return ent.getExpiresAt() == null || ent.getExpiresAt().after(new Date());
    }

    public void enforceCloudStorageEntitlement(String tenantId, String deviceId) {
        if (!enforceRecordingEntitlement) {
            return;
        }
        if (!hasActiveCloudStorageEntitlement(tenantId, deviceId)) {
            throw new ServiceException("设备尚未开通有效的云存储服务套餐，请先前往工作台·服务商城开通", 403);
        }
    }

    public VlsDeviceEntitlement requireOwnedEntitlement(String entitlementId, String tenantId) {
        if (StringUtils.isBlank(entitlementId)) {
            throw new ServiceException("权益 ID 不能为空", 400);
        }
        VlsDeviceEntitlement ent = entitlementMapper.selectOne(new LambdaQueryWrapper<VlsDeviceEntitlement>()
                .eq(VlsDeviceEntitlement::getId, entitlementId.trim())
                .eq(VlsDeviceEntitlement::getTenantId, tenantId));
        if (ent == null) {
            throw new ServiceException("服务权益不存在或无权操作", 404);
        }
        return ent;
    }

    private long queryRecordedStorageBytes(String tenantId) {
        try {
            Long total = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(SUM(s.size_bytes), 0) " +
                            "FROM vls_platform_record_segment s " +
                            "JOIN vls_platform_record_source r ON r.id = s.source_id " +
                            "WHERE r.tenant_id = ?",
                    Long.class, tenantId);
            return total == null ? 0L : total;
        } catch (Exception ex) {
            return 0L;
        }
    }
}
