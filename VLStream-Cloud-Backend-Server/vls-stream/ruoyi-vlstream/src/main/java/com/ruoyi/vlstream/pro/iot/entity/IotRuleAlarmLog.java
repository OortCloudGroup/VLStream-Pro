package com.ruoyi.vlstream.pro.iot.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("iot_rule_alarm_log")
public class IotRuleAlarmLog {

    @TableId
    private String id;
    private String tenantId;
    private String triggerId;
    private String productId;
    private String deviceId;
    private String identifier;
    private String triggerValue;
    private String alarmMessage;
    private String sendStatus;
    private String errorMessage;
    private Date triggeredAt;
}
