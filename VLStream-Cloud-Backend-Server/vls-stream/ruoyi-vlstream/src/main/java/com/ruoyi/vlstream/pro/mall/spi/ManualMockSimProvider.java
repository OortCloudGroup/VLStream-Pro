package com.ruoyi.vlstream.pro.mall.spi;

import com.ruoyi.vlstream.pro.mall.entity.VlsSimCard;
import org.springframework.stereotype.Service;

/**
 * Default V1 carrier SPI implementation providing deterministic simulated usage snapshots for manual/dev sync.
 */
@Service
public class ManualMockSimProvider implements SimCarrierProvider {

    @Override
    public String getProviderCode() {
        return "MANUAL_MOCK";
    }

    @Override
    public SimUsageSnapshot queryUsage(VlsSimCard card) {
        long quota = card.getMonthlyQuotaMb() == null ? 0L : Math.max(0L, card.getMonthlyQuotaMb());
        long current = card.getUsedMb() == null ? 0L : Math.max(0L, card.getUsedMb());
        long step = quota > 0 ? Math.max(128L, quota / 20L) : 256L;
        long nextUsed = quota > 0 ? Math.min(quota, current + step) : current + step;
        return new SimUsageSnapshot(nextUsed, quota, getProviderCode());
    }
}
