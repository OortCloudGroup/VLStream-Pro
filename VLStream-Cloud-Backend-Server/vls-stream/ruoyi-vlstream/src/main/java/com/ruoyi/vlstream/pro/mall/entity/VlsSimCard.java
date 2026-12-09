package com.ruoyi.vlstream.pro.mall.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.util.Date;

@Data
@TableName("vls_sim_card")
public class VlsSimCard {

    @TableId
    private String id;
    private String tenantId;
    private String iccid;
    private String carrier;
    private String deviceId;
    private String deviceName;
    private String regionName;
    private String entitlementId;
    private String licenseCode;
    private String planLabel;
    private Long monthlyQuotaMb;
    private Long usedMb;
    private String status;
    private Date expiresAt;
    private Date lastSyncedAt;
    @Version
    private Integer revision;
    @TableLogic(value = "0", delval = "1")
    private String delFlag;
    private String createBy;
    private Date createTime;
    private Date updateTime;
}
