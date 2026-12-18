package com.school.history.controller.admin;

import com.school.history.common.result.Result;
import com.school.history.service.SysConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 系统配置 · 后台接口。
 *
 * <p>权限：仅超级管理员（SUPER_ADMIN），与「系统管理」菜单的可见范围保持一致。</p>
 */
@Tag(name = "23-系统配置(后台)", description = "站点基础信息读取与保存")
@RestController
@RequestMapping("/api/admin/config")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminConfigController {

    private final SysConfigService sysConfigService;

    /**
     * 读取全部配置。
     *
     * @return 配置键值对
     */
    @Operation(summary = "读取系统配置", description = "返回全部可配置项，供后台表单回显")
    @GetMapping
    public Result<Map<String, String>> getConfig() {
        return Result.ok(sysConfigService.getAdminConfig());
    }

    /**
     * 批量保存配置。
     *
     * @param configs 配置键值对
     * @return 操作结果
     */
    @Operation(summary = "保存系统配置", description = "按配置键覆盖式更新，保存后前台公开配置同步生效")
    @PutMapping
    public Result<Void> updateConfig(@RequestBody Map<String, String> configs) {
        sysConfigService.updateConfig(configs);
        return Result.ok("保存成功", null);
    }
}
