package com.ruoyi.vlstream.pro.mall.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.vlstream.pro.common.ProAuthContext;
import com.ruoyi.vlstream.test.vlstream.enums.CameraApplyStatusEnum;
import com.ruoyi.vlstream.test.vlstream.pojo.dto.CameraApplyApproveDTO;
import com.ruoyi.vlstream.test.vlstream.pojo.dto.CameraApplyRejectDTO;
import com.ruoyi.vlstream.test.vlstream.pojo.entity.CameraApplyRecord;
import com.ruoyi.vlstream.test.vlstream.service.IVlsCameraApplyRecordService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Real workspace approval summary and pending queue backed by vls_camera_apply_record.
 */
@Service
@RequiredArgsConstructor
public class ProWorkspaceApprovalService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final JdbcTemplate jdbcTemplate;
    private final IVlsCameraApplyRecordService cameraApplyRecordService;

    public Map<String, Object> getSummary() {
        String tenantId = ProAuthContext.requireTenantId();
        LocalDate today = LocalDate.now(ZONE);
        Date todayStart = Date.from(today.atStartOfDay(ZONE).toInstant());
        Date yesterdayStart = Date.from(today.minusDays(1).atStartOfDay(ZONE).toInstant());

        long pendingCount = queryCount(
                "SELECT COUNT(*) FROM vls_camera_apply_record WHERE tenant_id = ? AND is_deleted = 0 AND apply_status = 'pending'",
                tenantId);
        long approvedCount = queryCount(
                "SELECT COUNT(*) FROM vls_camera_apply_record WHERE tenant_id = ? AND is_deleted = 0 AND apply_status IN ('approved','completed')",
                tenantId);
        long totalCount = queryCount(
                "SELECT COUNT(*) FROM vls_camera_apply_record WHERE tenant_id = ? AND is_deleted = 0",
                tenantId);

        long pendingToday = queryCount(
                "SELECT COUNT(*) FROM vls_camera_apply_record WHERE tenant_id = ? AND is_deleted = 0 AND apply_status = 'pending' AND create_time >= ?",
                tenantId, todayStart);
        long pendingYesterday = queryCount(
                "SELECT COUNT(*) FROM vls_camera_apply_record WHERE tenant_id = ? AND is_deleted = 0 AND apply_status = 'pending' AND create_time >= ? AND create_time < ?",
                tenantId, yesterdayStart, todayStart);

        long approvedToday = queryCount(
                "SELECT COUNT(*) FROM vls_camera_apply_record WHERE tenant_id = ? AND is_deleted = 0 AND apply_status IN ('approved','completed') AND approve_time >= ?",
                tenantId, todayStart);
        long approvedYesterday = queryCount(
                "SELECT COUNT(*) FROM vls_camera_apply_record WHERE tenant_id = ? AND is_deleted = 0 AND apply_status IN ('approved','completed') AND approve_time >= ? AND approve_time < ?",
                tenantId, yesterdayStart, todayStart);

        long totalToday = queryCount(
                "SELECT COUNT(*) FROM vls_camera_apply_record WHERE tenant_id = ? AND is_deleted = 0 AND create_time >= ?",
                tenantId, todayStart);
        long totalYesterday = queryCount(
                "SELECT COUNT(*) FROM vls_camera_apply_record WHERE tenant_id = ? AND is_deleted = 0 AND create_time >= ? AND create_time < ?",
                tenantId, yesterdayStart, todayStart);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("pendingCount", pendingCount);
        result.put("approvedCount", approvedCount);
        result.put("totalCount", totalCount);
        result.put("pendingDeltaYesterday", pendingToday - pendingYesterday);
        result.put("approvedDeltaYesterday", approvedToday - approvedYesterday);
        result.put("totalDeltaYesterday", totalToday - totalYesterday);
        return result;
    }

    public Map<String, Object> listPending(int page, int size) {
        String tenantId = ProAuthContext.requireTenantId();
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        int offset = (safePage - 1) * safeSize;

        long total = queryCount(
                "SELECT COUNT(*) FROM vls_camera_apply_record WHERE tenant_id = ? AND is_deleted = 0 AND apply_status = 'pending'",
                tenantId);

        List<Map<String, Object>> records = total == 0 ? Collections.<Map<String, Object>>emptyList()
                : jdbcTemplate.queryForList(
                "SELECT r.id, r.device_info_id AS deviceInfoId, " +
                        "COALESCE(d.device_name, CONCAT('设备#', r.device_info_id)) AS deviceName, " +
                        "COALESCE(d.device_id, CAST(r.device_info_id AS CHAR)) AS deviceId, " +
                        "COALESCE(d.device_type, '摄像机') AS deviceType, " +
                        "COALESCE(d.address, d.region, '-') AS position, " +
                        "r.apply_reason AS applyReason, r.apply_remark AS applyRemark, " +
                        "r.apply_user_name AS applicant, r.apply_time AS applyTime, " +
                        "r.apply_status AS applyStatus " +
                        "FROM vls_camera_apply_record r " +
                        "LEFT JOIN vls_device_info d ON d.id = r.device_info_id AND d.is_deleted = 0 " +
                        "WHERE r.tenant_id = ? AND r.is_deleted = 0 AND r.apply_status = 'pending' " +
                        "ORDER BY r.create_time DESC LIMIT ? OFFSET ?",
                tenantId, safeSize, offset);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("total", total);
        result.put("page", safePage);
        result.put("size", safeSize);
        result.put("records", records);
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean approve(Long id, String comment) {
        CameraApplyRecord record = requireOwnedPendingRecord(id);
        CameraApplyApproveDTO dto = new CameraApplyApproveDTO();
        dto.setId(record.getId());
        dto.setApproveUserName(ProAuthContext.currentUsername());
        dto.setApprovalComment(StringUtils.defaultIfBlank(comment, "工作台快速审批通过"));
        return Boolean.TRUE.equals(cameraApplyRecordService.approve(dto));
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean reject(Long id, String comment) {
        CameraApplyRecord record = requireOwnedPendingRecord(id);
        CameraApplyRejectDTO dto = new CameraApplyRejectDTO();
        dto.setId(record.getId());
        dto.setApproveUserName(ProAuthContext.currentUsername());
        dto.setApprovalComment(StringUtils.defaultIfBlank(comment, "工作台审批驳回"));
        return Boolean.TRUE.equals(cameraApplyRecordService.reject(dto));
    }

    private CameraApplyRecord requireOwnedPendingRecord(Long id) {
        String tenantId = ProAuthContext.requireTenantId();
        if (id == null) {
            throw new ServiceException("申请单ID不能为空", 400);
        }
        CameraApplyRecord record = cameraApplyRecordService.getById(id);
        if (record == null || !StringUtils.equals(tenantId, record.getTenantId())) {
            throw new ServiceException("审批记录不存在或无权操作", 404);
        }
        if (!CameraApplyStatusEnum.pending.equals(record.getApplyStatus())) {
            throw new ServiceException("该记录已处理，请勿重复操作", 400);
        }
        return record;
    }

    private long queryCount(String sql, Object... args) {
        Long count = jdbcTemplate.queryForObject(sql, Long.class, args);
        return count == null ? 0L : count;
    }
}
