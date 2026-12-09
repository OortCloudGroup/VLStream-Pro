package com.ruoyi.vlstream.pro.iot.service;

import cn.hutool.crypto.digest.HMac;
import cn.hutool.crypto.digest.HmacAlgorithm;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.vlstream.pro.common.ProAuthContext;
import com.ruoyi.vlstream.pro.iot.entity.IotDevice;
import com.ruoyi.vlstream.pro.iot.entity.IotDeviceShadow;
import com.ruoyi.vlstream.pro.iot.entity.IotProduct;
import com.ruoyi.vlstream.pro.iot.mapper.IotDeviceMapper;
import com.ruoyi.vlstream.pro.iot.mapper.IotDeviceShadowMapper;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IotDeviceService {

    private final IotDeviceMapper deviceMapper;
    private final IotDeviceShadowMapper shadowMapper;
    private final IotProductService productService;

    public List<IotDevice> listDevices(String productId, String nodeType, String onlineStatus, String keyword) {
        String tenantId = ProAuthContext.requireTenantId();
        LambdaQueryWrapper<IotDevice> query = new LambdaQueryWrapper<IotDevice>()
                .eq(IotDevice::getTenantId, tenantId)
                .eq(IotDevice::getDelFlag, "0");
        if (StringUtils.isNotBlank(productId)) {
            query.eq(IotDevice::getProductId, productId.trim());
        }
        if (StringUtils.isNotBlank(nodeType)) {
            query.eq(IotDevice::getNodeType, nodeType.trim());
        }
        if (StringUtils.isNotBlank(onlineStatus)) {
            query.eq(IotDevice::getOnlineStatus, onlineStatus.trim());
        }
        if (StringUtils.isNotBlank(keyword)) {
            query.and(w -> w.like(IotDevice::getDeviceName, keyword.trim())
                    .or().like(IotDevice::getDeviceId, keyword.trim()));
        }
        query.orderByDesc(IotDevice::getCreateTime);
        return deviceMapper.selectList(query);
    }

    public IotDevice getDevice(String deviceId) {
        String tenantId = ProAuthContext.requireTenantId();
        return requireOwnedDevice(deviceId, tenantId);
    }

    public List<IotDevice> listSubDevices(String gatewayDeviceId) {
        String tenantId = ProAuthContext.requireTenantId();
        requireOwnedDevice(gatewayDeviceId, tenantId);
        return deviceMapper.selectList(new LambdaQueryWrapper<IotDevice>()
                .eq(IotDevice::getTenantId, tenantId)
                .eq(IotDevice::getParentGatewayDeviceId, gatewayDeviceId)
                .eq(IotDevice::getDelFlag, "0")
                .orderByDesc(IotDevice::getCreateTime));
    }

    @Transactional(rollbackFor = Exception.class)
    public IotDevice registerDevice(IotDevice input) {
        String tenantId = ProAuthContext.requireTenantId();
        if (input == null || StringUtils.isBlank(input.getProductId()) || StringUtils.isBlank(input.getDeviceName())) {
            throw new ServiceException("所属产品和设备名称不能为空", 400);
        }
        IotProduct product = productService.requireOwnedProduct(input.getProductId(), tenantId);
        String deviceId = StringUtils.isBlank(input.getDeviceId())
                ? "dev-" + UUID.randomUUID().toString().substring(0, 12)
                : input.getDeviceId().trim();
        validateDeviceId(deviceId);

        IotDevice existing = deviceMapper.selectByDeviceIdUnscoped(deviceId);
        if (existing != null) {
            throw new ServiceException("设备ID已存在: " + deviceId, 409);
        }

        String nodeType = StringUtils.defaultIfBlank(input.getNodeType(), product.getNodeType());
        if ("SUB_DEVICE".equalsIgnoreCase(nodeType)) {
            if (StringUtils.isBlank(input.getParentGatewayDeviceId())) {
                throw new ServiceException("子设备必须绑定所属网关设备ID", 400);
            }
            IotDevice gateway = requireOwnedDevice(input.getParentGatewayDeviceId().trim(), tenantId);
            if (!"GATEWAY".equalsIgnoreCase(gateway.getNodeType())) {
                throw new ServiceException("所选父设备并非网关类型: " + gateway.getDeviceId(), 400);
            }
        }

        String secret = UUID.randomUUID().toString().replace("-", "");
        String bindingProof = computeBindingProof(deviceId, tenantId, secret);
        Date now = new Date();

        IotDevice device = new IotDevice();
        device.setId(UUID.randomUUID().toString());
        device.setTenantId(tenantId);
        device.setDeviceId(deviceId);
        device.setProductId(product.getId());
        device.setProductKey(product.getProductKey());
        device.setModelVersion(product.getPublishedVersion() != null && product.getPublishedVersion() > 0 ? product.getPublishedVersion() : 1);
        device.setDeviceName(input.getDeviceName().trim());
        device.setNodeType(nodeType);
        device.setParentGatewayDeviceId(StringUtils.trimToNull(input.getParentGatewayDeviceId()));
        device.setOnlineStatus("UNKNOWN");
        device.setTenantBindingProof(bindingProof);
        device.setDeviceSecretEnc(secret);
        device.setExternalAdapterRefJson(input.getExternalAdapterRefJson());
        device.setLongitude(input.getLongitude());
        device.setLatitude(input.getLatitude());
        device.setAddress(input.getAddress());
        device.setRevision(1);
        device.setDelFlag("0");
        device.setCreateBy(ProAuthContext.currentUsername());
        device.setCreateTime(now);
        device.setUpdateTime(now);
        deviceMapper.insert(device);

        IotDeviceShadow shadow = new IotDeviceShadow();
        shadow.setDeviceId(deviceId);
        shadow.setTenantId(tenantId);
        shadow.setReportedJson("{}");
        shadow.setDesiredJson("{}");
        shadow.setMetadataJson("{}");
        shadow.setReportedVersion(0L);
        shadow.setDesiredVersion(0L);
        shadow.setUpdatedAt(now);
        shadowMapper.insert(shadow);

        return device;
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteDevice(String deviceId) {
        String tenantId = ProAuthContext.requireTenantId();
        IotDevice existing = requireOwnedDevice(deviceId, tenantId);
        if ("GATEWAY".equalsIgnoreCase(existing.getNodeType())) {
            Long childCount = deviceMapper.selectCount(new LambdaQueryWrapper<IotDevice>()
                    .eq(IotDevice::getTenantId, tenantId)
                    .eq(IotDevice::getParentGatewayDeviceId, existing.getDeviceId())
                    .eq(IotDevice::getDelFlag, "0"));
            if (childCount != null && childCount > 0) {
                throw new ServiceException("网关下仍有 " + childCount + " 台子设备，请先解绑或删除子设备", 400);
            }
        }
        deviceMapper.deleteById(existing.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateOnlineStatus(String tenantId, String deviceId, String status, Date heartbeatAt) {
        IotDevice device = requireOwnedDevice(deviceId, tenantId);
        Date now = heartbeatAt == null ? new Date() : heartbeatAt;
        device.setOnlineStatus(status);
        if ("ONLINE".equalsIgnoreCase(status)) {
            device.setLastHeartbeatAt(now);
        }
        device.setUpdateTime(now);
        deviceMapper.updateById(device);

        if ("GATEWAY".equalsIgnoreCase(device.getNodeType()) && "OFFLINE".equalsIgnoreCase(status)) {
            List<IotDevice> children = deviceMapper.selectList(new LambdaQueryWrapper<IotDevice>()
                    .eq(IotDevice::getTenantId, tenantId)
                    .eq(IotDevice::getParentGatewayDeviceId, device.getDeviceId())
                    .eq(IotDevice::getDelFlag, "0"));
            if (children != null) {
                for (IotDevice child : children) {
                    child.setOnlineStatus("OFFLINE");
                    child.setUpdateTime(now);
                    deviceMapper.updateById(child);
                }
            }
        }
    }

    public IotDevice requireOwnedDevice(String deviceId, String tenantId) {
        if (StringUtils.isBlank(deviceId)) {
            throw new ServiceException("设备ID不能为空", 400);
        }
        IotDevice device = deviceMapper.selectOne(new LambdaQueryWrapper<IotDevice>()
                .eq(IotDevice::getTenantId, tenantId)
                .eq(IotDevice::getDeviceId, deviceId.trim())
                .eq(IotDevice::getDelFlag, "0"));
        if (device == null) {
            throw new ServiceException("设备不存在或无权访问", 404);
        }
        return device;
    }

    public static String computeBindingProof(String deviceId, String tenantId, String secret) {
        HMac hmac = new HMac(HmacAlgorithm.HmacSHA256, secret.getBytes(StandardCharsets.UTF_8));
        return hmac.digestHex(deviceId + ":" + tenantId);
    }

    public static void validateDeviceId(String deviceId) {
        if (StringUtils.isBlank(deviceId)
                || deviceId.contains("/")
                || deviceId.contains("+")
                || deviceId.contains("#")
                || deviceId.length() > 64) {
            throw new ServiceException("非法 deviceId（不可为空、超长或包含 / + #）", 400);
        }
    }
}
