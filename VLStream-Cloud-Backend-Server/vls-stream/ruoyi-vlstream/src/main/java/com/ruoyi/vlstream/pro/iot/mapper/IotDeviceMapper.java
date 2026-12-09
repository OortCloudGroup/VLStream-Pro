package com.ruoyi.vlstream.pro.iot.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.vlstream.pro.iot.entity.IotDevice;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface IotDeviceMapper extends BaseMapper<IotDevice> {

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM iot_device WHERE device_id = #{deviceId} AND del_flag = '0' LIMIT 1")
    IotDevice selectByDeviceIdUnscoped(@Param("deviceId") String deviceId);
}
