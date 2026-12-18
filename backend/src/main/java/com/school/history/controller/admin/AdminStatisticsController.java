package com.school.history.controller.admin;

import com.school.history.common.result.Result;
import com.school.history.service.StatisticsService;
import com.school.history.vo.AdminStatisticsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 数据概览 · 后台接口。
 *
 * <p>权限：内容管理员及以上角色，与「数据概览」菜单的可见范围保持一致。</p>
 */
@Tag(name = "24-数据概览(后台)", description = "内容量、审核待办与用户数统计")
@RestController
@RequestMapping("/api/admin/statistics")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CONTENT_ADMIN')")
public class AdminStatisticsController {

    private final StatisticsService statisticsService;

    /**
     * 概览统计。
     *
     * @return 统计数据
     */
    @Operation(summary = "概览统计", description = "返回文章、栏目、图库、大事记、轮播、留言/投稿待审与用户总数")
    @GetMapping
    public Result<AdminStatisticsVO> overview() {
        return Result.ok(statisticsService.overview());
    }
}
