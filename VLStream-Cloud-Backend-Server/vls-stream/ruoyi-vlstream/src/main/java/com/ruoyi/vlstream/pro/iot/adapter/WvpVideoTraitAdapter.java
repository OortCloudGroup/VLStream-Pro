package com.ruoyi.vlstream.pro.iot.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.vlstream.pro.common.ProAuthContext;
import com.ruoyi.vlstream.pro.iot.entity.IotProduct;
import com.ruoyi.vlstream.pro.iot.entity.IotVideoRestreamTask;
import com.ruoyi.vlstream.pro.iot.mapper.IotVideoRestreamTaskMapper;
import com.ruoyi.vlstream.pro.iot.service.IotProductService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Bridges video_stream/ptz_control/recording Traits to WVP/ZLM capabilities without coupling MQTT to media frames.
 */
@Service
@RequiredArgsConstructor
public class WvpVideoTraitAdapter {

    private final IotProductService productService;
    private final IotVideoRestreamTaskMapper restreamTaskMapper;

    public Map<String, Object> getVideoIntegrationOverview(String productId) {
        String tenantId = ProAuthContext.requireTenantId();
        IotProduct product = productService.requireOwnedProduct(productId, tenantId);
        List<IotVideoRestreamTask> restreams = restreamTaskMapper.selectList(
                new LambdaQueryWrapper<IotVideoRestreamTask>()
                        .eq(IotVideoRestreamTask::getTenantId, tenantId)
                        .eq(IotVideoRestreamTask::getProductId, product.getId())
                        .eq(IotVideoRestreamTask::getDelFlag, "0")
                        .orderByDesc(IotVideoRestreamTask::getCreateTime));

        Map<String, Object> overview = new LinkedHashMap<String, Object>();
        overview.put("productId", product.getId());
        overview.put("protocolType", product.getProtocolType());
        overview.put("cascadeRoute", "/gbmanger/platform");
        overview.put("nvrCloudStorageRoute", "/service-mall/cloud-storage");
        overview.put("mediaPlane", "WVP + ZLMediaKit / WebRTC");
        overview.put("restreams", restreams);
        return overview;
    }

    @Transactional(rollbackFor = Exception.class)
    public IotVideoRestreamTask createRestreamTask(String productId, IotVideoRestreamTask input) {
        String tenantId = ProAuthContext.requireTenantId();
        productService.requireOwnedProduct(productId, tenantId);
        if (input == null || StringUtils.isBlank(input.getName()) || StringUtils.isBlank(input.getTargetRtmpUrl())) {
            throw new ServiceException("转推任务名称与目标 RTMP/SRT 地址不能为空", 400);
        }
        String url = input.getTargetRtmpUrl().trim();
        if (!url.startsWith("rtmp://") && !url.startsWith("rtmps://") && !url.startsWith("srt://")) {
            throw new ServiceException("转推目标地址必须以 rtmp://、rtmps:// 或 srt:// 开头", 400);
        }
        Date now = new Date();
        IotVideoRestreamTask task = new IotVideoRestreamTask();
        task.setId(UUID.randomUUID().toString());
        task.setTenantId(tenantId);
        task.setProductId(productId);
        task.setDeviceId(input.getDeviceId());
        task.setName(input.getName().trim());
        task.setTargetRtmpUrl(url);
        task.setStreamKeyEnc(input.getStreamKeyEnc());
        task.setStatus("READY");
        task.setEnabled(input.getEnabled() == null ? 1 : input.getEnabled());
        task.setRevision(1);
        task.setDelFlag("0");
        task.setCreateBy(ProAuthContext.currentUsername());
        task.setCreateTime(now);
        task.setUpdateTime(now);
        restreamTaskMapper.insert(task);
        return task;
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteRestreamTask(String productId, String taskId) {
        String tenantId = ProAuthContext.requireTenantId();
        productService.requireOwnedProduct(productId, tenantId);
        IotVideoRestreamTask existing = restreamTaskMapper.selectOne(
                new LambdaQueryWrapper<IotVideoRestreamTask>()
                        .eq(IotVideoRestreamTask::getId, taskId)
                        .eq(IotVideoRestreamTask::getTenantId, tenantId)
                        .eq(IotVideoRestreamTask::getProductId, productId));
        if (existing != null) {
            restreamTaskMapper.deleteById(existing.getId());
        }
    }
}
