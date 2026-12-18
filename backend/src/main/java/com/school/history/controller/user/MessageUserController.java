package com.school.history.controller.user;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.MessageQueryDTO;
import com.school.history.dto.MessageSubmitDTO;
import com.school.history.service.MessageService;
import com.school.history.vo.MessageVO;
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
 * 校友留言 · 个人中心接口（/api/user/**，任意已登录角色可访问）。
 *
 * <p>提交人与查询范围一律取自 token 解析的当前用户，前端无法指定 userId，天然避免越权。</p>
 */
@Tag(name = "03-个人互动(需登录)", description = "我的留言、我的投稿、我的收藏")
@RestController
@RequestMapping("/api/user/messages")
@RequiredArgsConstructor
@Validated
public class MessageUserController {

    private final MessageService messageService;

    /**
     * 提交留言。
     *
     * @param dto 留言内容
     * @return 新留言ID
     */
    @Operation(summary = "提交留言", description = "提交后状态为待审核，审核通过后才会在前台展示")
    @PostMapping
    public Result<Long> submit(@Valid @RequestBody MessageSubmitDTO dto) {
        return Result.ok("提交成功，等待审核", messageService.submit(dto));
    }

    /**
     * 我的留言分页。
     *
     * @param query 关键词、分页参数
     * @return 分页结果（含审核状态与备注）
     */
    @Operation(summary = "我的留言分页", description = "仅返回当前登录用户自己的留言，含审核状态与审核备注")
    @GetMapping
    public Result<PageResult<MessageVO>> pageMine(@Valid MessageQueryDTO query) {
        return Result.ok(messageService.pageMine(query));
    }

    /**
     * 删除自己的留言。
     *
     * @param id 留言ID
     * @return 操作结果
     */
    @Operation(summary = "删除我的留言", description = "逻辑删除；非本人留言返回 403")
    @DeleteMapping("/{id}")
    public Result<Void> deleteMine(
            @Parameter(description = "留言ID", required = true, example = "1")
            @PathVariable @Positive(message = "留言ID必须为正整数") Long id) {
        messageService.deleteMine(id);
        return Result.ok("删除成功", null);
    }
}
