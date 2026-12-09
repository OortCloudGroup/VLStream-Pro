package com.ruoyi.vlstream.pro.mall.spi;

import com.ruoyi.vlstream.pro.mall.entity.VlsServiceCatalog;
import com.ruoyi.vlstream.pro.mall.entity.VlsSmartServiceBinding;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

/**
 * Routes smart service device bindings to the corresponding execution plane descriptor (CLOUD_AI / EDGE_OM / EDGE_EVENT).
 */
@Service
public class DefaultSmartServiceProvisioner implements SmartServiceProvisioner {

    @Override
    public ProvisionResult provision(VlsSmartServiceBinding binding, VlsServiceCatalog sku) {
        String mode = StringUtils.defaultIfBlank(sku.getRouteMode(), "CLOUD_AI");
        if ("EDGE_OM".equalsIgnoreCase(mode)) {
            return new ProvisionResult("QUEUED",
                    "已登记端侧模型下发策略（通过 VlsModelDispatchController / MQTT 推送）: " + sku.getSkuCode());
        }
        if ("EDGE_EVENT".equalsIgnoreCase(mode)) {
            return new ProvisionResult("PROVISIONED",
                    "已激活端侧事件检测规则与 ROI 区域配置: " + sku.getSkuCode());
        }
        if ("SS-CROWD-COUNT".equalsIgnoreCase(sku.getSkuCode())) {
            return new ProvisionResult("PROVISIONED",
                    "已绑定云端人流统计通道配置（对接 CloudDeviceController /passage-report）");
        }
        return new ProvisionResult("PROVISIONED",
                "已激活云端 AI 智能分析绑定（对接 CloudAiController）: " + sku.getSkuCode());
    }
}
