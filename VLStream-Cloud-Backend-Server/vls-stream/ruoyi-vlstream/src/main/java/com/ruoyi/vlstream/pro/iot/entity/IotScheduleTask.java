package com.ruoyi.vlstream.pro.iot.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.util.Date;

@Data
@TableName("iot_schedule_task")
public class IotScheduleTask {

    @TableId
    private String id;
    private String tenantId;
    private String productId;
    private String name;
    private String execMode;
    private String cycleType;
    private Integer intervalDays;
    private String triggerTime;
    private Date startTime;
    private Date endTime;
    private String timezone;
    private String targetDeviceScope;
    private String targetDeviceIdsJson;
    private String serviceIdentifier;
    private String commandPayloadJson;
    private String description;
    private Integer enabled;
    private Date lastRunAt;
    @Version
    private Integer revision;
    @TableLogic(value = "0", delval = "1")
    private String delFlag;
    private String createBy;
    private Date createTime;
    private Date updateTime;
}
