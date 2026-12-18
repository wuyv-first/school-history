package com.school.history.controller.publicapi;

import com.school.history.common.result.Result;
import com.school.history.service.SysConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 系统配置 · 前台公开接口。
 *
 * <p>只下发 is_public = 1 的配置项（站点名称、简介、联系方式等），供前台页头页脚渲染。</p>
 */
@Tag(name = "08-系统配置(公开)", description = "前台读取站点基础信息")
@RestController
@RequestMapping("/api/public/config")
@RequiredArgsConstructor
public class ConfigPublicController {

    private final SysConfigService sysConfigService;

    /**
     * 前台公开配置。
     *
     * @return 配置键值对
     */
    @Operation(summary = "前台公开配置", description = "返回站点名称、简介、联系方式、备案号等公开配置")
    @GetMapping
    public Result<Map<String, String>> getPublicConfig() {
        return Result.ok(sysConfigService.getPublicConfig());
    }
}
