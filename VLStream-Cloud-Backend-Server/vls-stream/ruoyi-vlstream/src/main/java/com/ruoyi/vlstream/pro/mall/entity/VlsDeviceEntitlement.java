package com.ruoyi.vlstream.pro.mall.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.util.Date;

@Data
@TableName("vls_device_entitlement")
public class VlsDeviceEntitlement {

    @TableId
    private String id;
    private String tenantId;
    private String licenseCode;
    private String orderId;
    private String skuCode;
    private String category;
    private String deviceId;
    private String deviceName;
    private String regionName;
    private String planLabel;
    private Integer retentionDays;
    private String status;
    private Date effectiveAt;
    private Date expiresAt;
    @Version
    private Integer revision;
    private String createBy;
    private Date createTime;
    private Date updateTime;
}
