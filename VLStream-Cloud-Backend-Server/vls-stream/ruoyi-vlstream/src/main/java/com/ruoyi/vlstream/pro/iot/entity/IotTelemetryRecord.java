package com.ruoyi.vlstream.pro.iot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("iot_telemetry_record")
public class IotTelemetryRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String tenantId;
    private String deviceId;
    private String productId;
    private String identifier;
    private Double valueNum;
    private String valueStr;
    private String payloadJson;
    private Date reportedAt;
}
