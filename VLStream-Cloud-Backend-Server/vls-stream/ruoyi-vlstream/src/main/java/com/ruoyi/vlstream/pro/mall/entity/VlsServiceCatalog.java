package com.ruoyi.vlstream.pro.mall.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("vls_service_catalog")
public class VlsServiceCatalog {

    @TableId
    private String id;
    private String skuCode;
    private String category;
    private String name;
    private String description;
    private String iconKey;
    private Long priceCents;
    private String billingCycle;
    private Integer trialDays;
    private String specJson;
    private String routeMode;
    private String status;
    private Integer sortOrder;
    private Date createTime;
}
