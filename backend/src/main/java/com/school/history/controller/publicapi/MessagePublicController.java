package com.school.history.controller.publicapi;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.MessageQueryDTO;
import com.school.history.service.MessageService;
import com.school.history.vo.MessageVO;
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
 * 校友留言 · 前台公开接口（无需登录）。
 *
 * <p>只暴露审核通过（audit_status=1）的留言，待审核与驳回内容对前台不可见。</p>
 */
@Tag(name = "14-校友留言(前台)", description = "已通过审核的校友留言，无需登录")
@RestController
@RequestMapping("/api/public/messages")
@RequiredArgsConstructor
@Validated
public class MessagePublicController {

    private final MessageService messageService;

    /**
     * 公开留言分页。
     *
     * @param query 关键词、分页参数
     * @return 分页结果，按提交时间倒序
     */
    @Operation(summary = "公开留言分页", description = "仅返回审核通过的留言，支持内容关键词筛选")
    @GetMapping
    public Result<PageResult<MessageVO>> page(@Valid MessageQueryDTO query) {
        return Result.ok(messageService.pageForPublic(query));
    }

    /**
     * 公开留言详情。
     *
     * @param id 留言ID
     * @return 留言详情
     */
    @Operation(summary = "留言详情", description = "仅返回审核通过的留言，其他状态返回 404")
    @GetMapping("/{id}")
    public Result<MessageVO> detail(
            @Parameter(description = "留言ID", required = true, example = "1")
            @PathVariable @Positive(message = "留言ID必须为正整数") Long id) {
        return Result.ok(messageService.detailForPublic(id));
    }
}
