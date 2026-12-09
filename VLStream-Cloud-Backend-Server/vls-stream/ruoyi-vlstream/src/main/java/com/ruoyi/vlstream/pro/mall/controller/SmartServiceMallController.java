package com.ruoyi.vlstream.pro.mall.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.ruoyi.vlstream.pro.mall.service.SmartServiceMallService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springblade.core.tool.api.R;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/vls/mall/smart-services")
@SaCheckLogin
@SaCheckPermission("vls:mall:smart-service")
@RequiredArgsConstructor
public class SmartServiceMallController {

    private final SmartServiceMallService smartServiceMallService;

    @GetMapping("/list")
    public R<?> list(@RequestParam(required = false) String keyword) {
        return R.data(smartServiceMallService.listServicesWithStatus(keyword));
    }

    @GetMapping("/{code}/bindings")
    public R<?> listBindings(@PathVariable String code) {
        return R.data(smartServiceMallService.listBindings(code));
    }

    @PostMapping("/{code}/bind-devices")
    public R<?> bindDevices(@PathVariable String code, @RequestBody BindDevicesRequest body) {
        return R.data(smartServiceMallService.bindDevices(code, body == null ? null : body.getDevices()));
    }

    @DeleteMapping("/bindings/{bindingId}")
    public R<?> unbind(@PathVariable String bindingId) {
        smartServiceMallService.unbindDevice(bindingId);
        return R.success("设备绑定已解除");
    }

    @Data
    public static class BindDevicesRequest {
        private List<SmartServiceMallService.DeviceBindingInput> devices;
    }
}
