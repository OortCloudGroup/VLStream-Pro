package com.ruoyi.vlstream.pro.iot.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("iot_trait_template")
public class IotTraitTemplate {

    @TableId
    private String id;
    private String traitCode;
    private String name;
    private String description;
    private String propertiesJson;
    private String eventsJson;
    private String servicesJson;
    private Integer isSystem;
    private Date createTime;
}
