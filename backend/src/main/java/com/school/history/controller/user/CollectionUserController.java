package com.school.history.controller.user;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.CollectionAddDTO;
import com.school.history.dto.CollectionQueryDTO;
import com.school.history.service.CollectionService;
import com.school.history.vo.CollectionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 我的收藏 · 个人中心接口（/api/user/**，任意已登录角色可访问）。
 *
 * <p>收藏属于个人数据：全部读写以 token 中的 userId 为准，不支持查看或取消他人收藏。</p>
 */
@Tag(name = "03-个人互动(需登录)", description = "我的留言、我的投稿、我的收藏")
@RestController
@RequestMapping("/api/user/collections")
@RequiredArgsConstructor
@Validated
public class CollectionUserController {

    private final CollectionService collectionService;

    /**
     * 收藏文章 / 图片 / 时间轴事件。
     *
     * @param dto 目标类型与目标ID
     * @return 收藏记录ID（重复收藏返回已有记录ID）
     */
    @Operation(summary = "添加收藏", description = "仅可收藏前台可见的内容；重复收藏为幂等操作，返回已有记录ID")
    @PostMapping
    public Result<Long> add(@Valid @RequestBody CollectionAddDTO dto) {
        return Result.ok("收藏成功", collectionService.add(dto));
    }

    /**
     * 我的收藏分页。
     *
     * @param query 目标类型、分页参数
     * @return 分页结果（含目标标题与主图）
     */
    @Operation(summary = "我的收藏分页", description = "仅返回当前登录用户的收藏，可按键目标类型筛选，并回填目标标题与主图")
    @GetMapping
    public Result<PageResult<CollectionVO>> pageMine(@Valid CollectionQueryDTO query) {
        return Result.ok(collectionService.pageMine(query));
    }

    /**
     * 取消收藏。
     *
     * @param id 收藏记录ID
     * @return 操作结果
     */
    @Operation(summary = "取消收藏", description = "逻辑删除；非本人收藏记录返回 403")
    @DeleteMapping("/{id}")
    public Result<Void> cancel(
            @Parameter(description = "收藏记录ID", required = true, example = "1")
            @PathVariable @Positive(message = "收藏记录ID必须为正整数") Long id) {
        collectionService.cancel(id);
        return Result.ok("已取消收藏", null);
    }

    /**
     * 查询当前用户是否已收藏指定目标。
     *
     * @param targetType 目标类型
     * @param targetId   目标ID
     * @return true 表示已收藏
     */
    @Operation(summary = "收藏状态查询", description = "用于详情页收藏按钮状态回显")
    @GetMapping("/check")
    public Result<Boolean> check(
            @Parameter(description = "收藏目标类型：ARTICLE/PHOTO/EVENT", required = true, example = "ARTICLE")
            @RequestParam @Pattern(regexp = "ARTICLE|PHOTO|EVENT",
                    message = "收藏目标类型只能为 ARTICLE、PHOTO、EVENT") String targetType,
            @Parameter(description = "收藏目标ID", required = true, example = "1")
            @RequestParam @Positive(message = "收藏目标ID必须为正整数") Long targetId) {
        return Result.ok(collectionService.isCollected(targetType, targetId));
    }
}
