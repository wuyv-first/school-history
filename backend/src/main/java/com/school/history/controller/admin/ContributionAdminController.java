package com.school.history.controller.admin;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.ContributionAuditDTO;
import com.school.history.dto.ContributionQueryDTO;
import com.school.history.service.ContributionService;
import com.school.history.vo.ContributionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 校史投稿 · 后台审核接口。
 *
 * <p>权限：内容管理员（CONTENT_ADMIN）及以上角色可访问。</p>
 */
@Tag(name = "30-审核中心(后台)", description = "留言审核与投稿审核")
@RestController
@RequestMapping("/api/admin/contributions")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CONTENT_ADMIN')")
public class ContributionAdminController {

    private final ContributionService contributionService;

    /**
     * 后台投稿分页。
     *
     * @param query 关键词、审核状态、分页参数
     * @return 分页结果（含待审核与驳回）
     */
    @Operation(summary = "投稿分页列表", description = "可按审核状态（待审核/通过/驳回）与标题/正文关键词筛选")
    @GetMapping
    public Result<PageResult<ContributionVO>> page(@Valid ContributionQueryDTO query) {
        return Result.ok(contributionService.pageForAdmin(query));
    }

    /**
     * 审核投稿。
     *
     * @param id  投稿ID
     * @param dto 审核结果、备注、是否转文章草稿与分类
     * @return 操作结果
     */
    @Operation(summary = "投稿审核", description = "通过(1)/驳回(2)；通过时可选择转为文章草稿（需指定分类，生成状态为草稿）")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(
            @Parameter(description = "投稿ID", required = true, example = "1")
            @PathVariable @Positive(message = "投稿ID必须为正整数") Long id,
            @Valid @RequestBody ContributionAuditDTO dto) {
        contributionService.audit(id, dto);
        return Result.ok("审核完成", null);
    }

    /**
     * 逻辑删除投稿。
     *
     * @param id 投稿ID
     * @return 操作结果
     */
    @Operation(summary = "删除投稿", description = "逻辑删除（is_deleted 置 1），数据不做物理清除")
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @Parameter(description = "投稿ID", required = true, example = "1")
            @PathVariable @Positive(message = "投稿ID必须为正整数") Long id) {
        contributionService.delete(id);
        return Result.ok("删除成功", null);
    }
}
