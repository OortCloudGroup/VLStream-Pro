package com.ruoyi.vlstream.pro.iot.store;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TelemetryPoint {
    private String deviceId;
    private String identifier;
    private Double valueNum;
    private String valueStr;
    private String payloadJson;
    private Date reportedAt;
}
