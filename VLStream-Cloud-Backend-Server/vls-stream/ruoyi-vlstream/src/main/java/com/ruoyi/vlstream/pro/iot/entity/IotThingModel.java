package com.ruoyi.vlstream.pro.iot.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("iot_thing_model")
public class IotThingModel {

    @TableId
    private String id;
    private String tenantId;
    private String productId;
    private Integer version;
    private String state;
    private String tslJson;
    private Date publishedAt;
    private Date createTime;
    private Date updateTime;
}
