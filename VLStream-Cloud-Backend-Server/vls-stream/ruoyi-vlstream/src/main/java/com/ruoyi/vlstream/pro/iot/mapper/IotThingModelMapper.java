package com.ruoyi.vlstream.pro.iot.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.vlstream.pro.iot.entity.IotThingModel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface IotThingModelMapper extends BaseMapper<IotThingModel> {

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM iot_thing_model WHERE product_id = #{productId} " +
            "ORDER BY version DESC LIMIT 1")
    IotThingModel selectLatestForProductUnscoped(@Param("productId") String productId);
}
