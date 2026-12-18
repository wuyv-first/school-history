package com.school.history.controller.admin;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.MessageAuditDTO;
import com.school.history.dto.MessageQueryDTO;
import com.school.history.service.MessageService;
import com.school.history.vo.MessageVO;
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
 * 校友留言 · 后台审核接口。
 *
 * <p>权限：内容管理员（CONTENT_ADMIN）及以上角色可访问。</p>
 */
@Tag(name = "30-审核中心(后台)", description = "留言审核与投稿审核")
@RestController
@RequestMapping("/api/admin/messages")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CONTENT_ADMIN')")
public class MessageAdminController {

    private final MessageService messageService;

    /**
     * 后台留言分页。
     *
     * @param query 关键词、审核状态、分页参数
     * @return 分页结果（含待审核与驳回）
     */
    @Operation(summary = "留言分页列表", description = "可按审核状态（待审核/通过/驳回）与内容关键词筛选")
    @GetMapping
    public Result<PageResult<MessageVO>> page(@Valid MessageQueryDTO query) {
        return Result.ok(messageService.pageForAdmin(query));
    }

    /**
     * 审核留言。
     *
     * @param id  留言ID
     * @param dto 审核结果 + 备注
     * @return 操作结果
     */
    @Operation(summary = "留言审核", description = "通过(1)/驳回(2)，同时记录审核人、审核时间与备注；留言不存在返回 404")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(
            @Parameter(description = "留言ID", required = true, example = "1")
            @PathVariable @Positive(message = "留言ID必须为正整数") Long id,
            @Valid @RequestBody MessageAuditDTO dto) {
        messageService.audit(id, dto);
        return Result.ok("审核完成", null);
    }

    /**
     * 逻辑删除留言。
     *
     * @param id 留言ID
     * @return 操作结果
     */
    @Operation(summary = "删除留言", description = "逻辑删除（is_deleted 置 1），数据不做物理清除")
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @Parameter(description = "留言ID", required = true, example = "1")
            @PathVariable @Positive(message = "留言ID必须为正整数") Long id) {
        messageService.delete(id);
        return Result.ok("删除成功", null);
    }
}
