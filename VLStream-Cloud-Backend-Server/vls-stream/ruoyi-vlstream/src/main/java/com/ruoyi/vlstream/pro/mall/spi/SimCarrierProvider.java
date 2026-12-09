package com.ruoyi.vlstream.pro.mall.spi;

import com.ruoyi.vlstream.pro.mall.entity.VlsSimCard;
import lombok.AllArgsConstructor;
import lombok.Data;

public interface SimCarrierProvider {

    String getProviderCode();

    SimUsageSnapshot queryUsage(VlsSimCard card);

    @Data
    @AllArgsConstructor
    class SimUsageSnapshot {
        private long usedMb;
        private long monthlyQuotaMb;
        private String providerCode;
    }
}
