package com.ruoyi.vlstream.pro.iot.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import com.ruoyi.vlstream.pro.common.ProAuthContext;
import com.ruoyi.vlstream.pro.iot.service.IotProductService;
import lombok.RequiredArgsConstructor;
import org.springblade.core.tool.api.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/vls/iot")
@SaCheckLogin
@RequiredArgsConstructor
public class IotThingModelController {

    private final IotProductService productService;

    @SaCheckPermission(value = {"vls:iot:product:list", "vls:iot:product:edit"}, mode = SaMode.OR)
    @GetMapping("/traits")
    public R<?> listTraits() {
        return R.data(productService.listTraits());
    }

    @SaCheckPermission(value = {"vls:iot:product:list", "vls:iot:product:edit"}, mode = SaMode.OR)
    @GetMapping("/thing-models/{productId}/versions")
    public R<?> listVersions(@PathVariable String productId) {
        String tenantId = ProAuthContext.requireTenantId();
        productService.requireOwnedProduct(productId, tenantId);
        return R.data(productService.listModelVersions(productId, tenantId));
    }
}
