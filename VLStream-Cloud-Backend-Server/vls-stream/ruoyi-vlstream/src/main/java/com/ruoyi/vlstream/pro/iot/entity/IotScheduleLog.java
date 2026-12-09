package com.ruoyi.vlstream.pro.iot.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("iot_schedule_log")
public class IotScheduleLog {

    @TableId
    private String id;
    private String tenantId;
    private String taskId;
    private String deviceId;
    private String commandMessageId;
    private String status;
    private String errorMessage;
    private Date executedAt;
}
