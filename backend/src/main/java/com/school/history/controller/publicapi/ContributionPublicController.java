package com.school.history.controller.publicapi;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.ContributionQueryDTO;
import com.school.history.service.ContributionService;
import com.school.history.vo.ContributionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 校史投稿 · 前台公开接口（无需登录）。
 *
 * <p>只暴露审核通过（audit_status=1）的投稿，且不返回投稿人联系方式。</p>
 */
@Tag(name = "15-校史投稿(前台)", description = "已通过审核的校史投稿，无需登录")
@RestController
@RequestMapping("/api/public/contributions")
@RequiredArgsConstructor
@Validated
public class ContributionPublicController {

    private final ContributionService contributionService;

    /**
     * 公开投稿分页。
     *
     * @param query 关键词、分页参数
     * @return 分页结果，按提交时间倒序
     */
    @Operation(summary = "公开投稿分页", description = "仅返回审核通过的投稿，支持标题/正文关键词筛选，不返回联系方式")
    @GetMapping
    public Result<PageResult<ContributionVO>> page(@Valid ContributionQueryDTO query) {
        return Result.ok(contributionService.pageForPublic(query));
    }

    /**
     * 公开投稿详情。
     *
     * @param id 投稿ID
     * @return 投稿详情
     */
    @Operation(summary = "投稿详情", description = "仅返回审核通过的投稿，其他状态返回 404，不返回联系方式")
    @GetMapping("/{id}")
    public Result<ContributionVO> detail(
            @Parameter(description = "投稿ID", required = true, example = "1")
            @PathVariable @Positive(message = "投稿ID必须为正整数") Long id) {
        return Result.ok(contributionService.detailForPublic(id));
    }
}
