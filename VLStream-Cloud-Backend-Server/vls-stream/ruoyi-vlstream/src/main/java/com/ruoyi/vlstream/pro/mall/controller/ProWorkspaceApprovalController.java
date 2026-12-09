package com.ruoyi.vlstream.pro.mall.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.ruoyi.vlstream.pro.mall.service.ProWorkspaceApprovalService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springblade.core.tool.api.R;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/vls/workspace/approvals")
@SaCheckLogin
@RequiredArgsConstructor
public class ProWorkspaceApprovalController {

    private final ProWorkspaceApprovalService approvalService;

    @GetMapping("/summary")
    public R<?> summary() {
        return R.data(approvalService.getSummary());
    }

    @GetMapping("/pending")
    public R<?> pending(@RequestParam(defaultValue = "1") int page,
                        @RequestParam(defaultValue = "10") int size) {
        return R.data(approvalService.listPending(page, size));
    }

    @PostMapping("/{id}/approve")
    public R<?> approve(@PathVariable Long id, @RequestBody(required = false) ApprovalActionRequest body) {
        return R.data(approvalService.approve(id, body == null ? null : body.getComment()));
    }

    @PostMapping("/{id}/reject")
    public R<?> reject(@PathVariable Long id, @RequestBody(required = false) ApprovalActionRequest body) {
        return R.data(approvalService.reject(id, body == null ? null : body.getComment()));
    }

    @Data
    public static class ApprovalActionRequest {
        private String comment;
    }
}
