package com.ruoyi.vlstream.pro.mall.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("vls_subscription_order")
public class VlsSubscriptionOrder {

    @TableId
    private String id;
    private String tenantId;
    private String orderNo;
    private String billingBusinessId;
    private String skuCode;
    private String category;
    private String grantMode;
    private Integer quantity;
    private Integer durationDays;
    private Long amountCents;
    private String payerPlatformUserId;
    private String status;
    private String remark;
    private Date createTime;
    private Date updateTime;
}
