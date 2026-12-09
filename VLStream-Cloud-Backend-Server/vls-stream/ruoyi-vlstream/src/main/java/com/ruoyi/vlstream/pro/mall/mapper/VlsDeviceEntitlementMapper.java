package com.ruoyi.vlstream.pro.mall.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.vlstream.pro.mall.entity.VlsDeviceEntitlement;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface VlsDeviceEntitlementMapper extends BaseMapper<VlsDeviceEntitlement> {

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM vls_device_entitlement WHERE status IN ('TRIAL','ACTIVE','EXPIRING_SOON','GRACE_PERIOD')")
    List<VlsDeviceEntitlement> selectSweepCandidatesUnscoped();

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM vls_device_entitlement WHERE tenant_id = #{tenantId} AND category = #{category} " +
            "AND device_id = #{deviceId} AND status IN ('TRIAL','ACTIVE','EXPIRING_SOON','GRACE_PERIOD') " +
            "ORDER BY expires_at DESC LIMIT 1")
    VlsDeviceEntitlement selectActiveForDevice(@Param("tenantId") String tenantId,
                                               @Param("category") String category,
                                               @Param("deviceId") String deviceId);
}
