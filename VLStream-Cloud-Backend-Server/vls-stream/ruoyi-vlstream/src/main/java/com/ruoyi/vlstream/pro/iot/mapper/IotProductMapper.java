package com.ruoyi.vlstream.pro.iot.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.vlstream.pro.iot.entity.IotProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface IotProductMapper extends BaseMapper<IotProduct> {

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM iot_product WHERE del_flag = '0' AND is_template = 1 " +
            "AND (tenant_id = #{tenantId} OR tenant_id = '000000') " +
            "ORDER BY CASE WHEN tenant_id = '000000' THEN 0 ELSE 1 END, create_time DESC")
    List<IotProduct> selectVisibleTemplates(@Param("tenantId") String tenantId);

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM iot_product WHERE id = #{id} AND del_flag = '0' AND is_template = 1 " +
            "AND (tenant_id = #{tenantId} OR tenant_id = '000000') LIMIT 1")
    IotProduct selectVisibleTemplateById(@Param("id") String id, @Param("tenantId") String tenantId);

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM iot_product WHERE id = #{id} AND tenant_id = #{tenantId} AND del_flag = '0' LIMIT 1")
    IotProduct selectByIdScoped(@Param("id") String id, @Param("tenantId") String tenantId);
}
