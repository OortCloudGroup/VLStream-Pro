package com.ruoyi.vlstream.pro.mall.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("vls_sim_usage_log")
public class VlsSimUsageLog {

    @TableId
    private String id;
    private String tenantId;
    private String simCardId;
    private String iccid;
    private Long usedMb;
    private Long quotaMb;
    private String providerCode;
    private Date recordedAt;
}
