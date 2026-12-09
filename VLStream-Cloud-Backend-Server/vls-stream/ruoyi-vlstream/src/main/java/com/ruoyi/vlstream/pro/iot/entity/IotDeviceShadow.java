package com.ruoyi.vlstream.pro.iot.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("iot_device_shadow")
public class IotDeviceShadow {

    @TableId
    private String deviceId;
    private String tenantId;
    private String reportedJson;
    private String desiredJson;
    private String metadataJson;
    private Long reportedVersion;
    private Long desiredVersion;
    private Date updatedAt;
}
