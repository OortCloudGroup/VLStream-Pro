package com.ruoyi.vlstream.pro.iot.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("iot_device_command_log")
public class IotDeviceCommandLog {

    @TableId
    private String id;
    private String tenantId;
    private String deviceId;
    private String messageId;
    private String commandType;
    private String identifier;
    private String requestPayloadJson;
    private String responsePayloadJson;
    private String status;
    private String errorMessage;
    private Date createdAt;
    private Date ackedAt;
}
