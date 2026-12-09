package com.ruoyi.vlstream.pro.mall.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruoyi.vlstream.pro.mall.service.DeviceEntitlementService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springblade.core.tool.api.R;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/vls/mall/cloud-storage")
@SaCheckLogin
@SaCheckPermission("vls:mall:cloud-storage")
@RequiredArgsConstructor
public class CloudStorageMallController {

    private final DeviceEntitlementService entitlementService;

    @GetMapping("/summary")
    public R<?> summary() {
        return R.data(entitlementService.getCloudStorageSummary());
    }

    @GetMapping("/devices")
    public R<?> devices(@RequestParam(required = false) String keyword,
                        @RequestParam(required = false) String region,
                        @RequestParam(required = false) String status) {
        return R.data(entitlementService.listCloudStorageEntitlements(keyword, region, status));
    }

    @PostMapping("/entitlements/{id}/bind")
    public R<?> bindDevice(@PathVariable String id, @RequestBody BindDeviceRequest body) {
        return R.data(entitlementService.bindDevice(
                id,
                body == null ? null : body.getDeviceId(),
                body == null ? null : body.getDeviceName(),
                body == null ? null : body.getRegionName()));
    }

    @PutMapping("/entitlements/{id}/status")
    public R<?> updateStatus(@PathVariable String id, @RequestBody StatusRequest body) {
        return R.data(entitlementService.updateStatus(id, body == null ? null : body.getStatus()));
    }

    @PostMapping("/entitlements/{id}/renew")
    public R<?> renew(@PathVariable String id, @RequestBody(required = false) RenewRequest body) {
        return R.data(entitlementService.renew(id, body == null || body.getExtraDays() == null ? 30 : body.getExtraDays()));
    }

    @Data
    public static class BindDeviceRequest {
        private String deviceId;
        private String deviceName;
        private String regionName;
    }

    @Data
    public static class StatusRequest {
        private String status;
    }

    @Data
    public static class RenewRequest {
        private Integer extraDays;
    }
}
