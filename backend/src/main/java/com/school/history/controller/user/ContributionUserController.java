package com.school.history.controller.user;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.ContributionQueryDTO;
import com.school.history.dto.ContributionSubmitDTO;
import com.school.history.service.ContributionService;
import com.school.history.vo.ContributionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 校史投稿 · 个人中心接口（/api/user/**，任意已登录角色可访问）。
 */
@Tag(name = "03-个人互动(需登录)", description = "我的留言、我的投稿、我的收藏")
@RestController
@RequestMapping("/api/user/contributions")
@RequiredArgsConstructor
@Validated
public class ContributionUserController {

    private final ContributionService contributionService;

    /**
     * 提交投稿。
     *
     * @param dto 投稿内容
     * @return 新投稿ID
     */
    @Operation(summary = "提交投稿", description = "提交后状态为待审核，审核通过后才会在前台展示")
    @PostMapping
    public Result<Long> submit(@Valid @RequestBody ContributionSubmitDTO dto) {
        return Result.ok("提交成功，等待审核", contributionService.submit(dto));
    }

    /**
     * 我的投稿分页。
     *
     * @param query 关键词、分页参数
     * @return 分页结果（含审核状态与备注）
     */
    @Operation(summary = "我的投稿分页", description = "仅返回当前登录用户自己的投稿，含审核状态、审核备注与转文章ID")
    @GetMapping
    public Result<PageResult<ContributionVO>> pageMine(@Valid ContributionQueryDTO query) {
        return Result.ok(contributionService.pageMine(query));
    }

    /**
     * 删除自己的投稿。
     *
     * @param id 投稿ID
     * @return 操作结果
     */
    @Operation(summary = "删除我的投稿", description = "逻辑删除，仅未通过审核的投稿可删除；非本人投稿返回 403")
    @DeleteMapping("/{id}")
    public Result<Void> deleteMine(
            @Parameter(description = "投稿ID", required = true, example = "1")
            @PathVariable @Positive(message = "投稿ID必须为正整数") Long id) {
        contributionService.deleteMine(id);
        return Result.ok("删除成功", null);
    }
}
