package com.school.history.controller.admin;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.AdminArticleQueryDTO;
import com.school.history.dto.ArticleSaveDTO;
import com.school.history.dto.ArticleStatusDTO;
import com.school.history.service.ArticleService;
import com.school.history.vo.ArticleDetailVO;
import com.school.history.vo.ArticleListVO;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 文章资讯 · 后台管理接口。
 *
 * <p>权限：内容管理员（CONTENT_ADMIN）及以上角色可访问，权限由 {@link PreAuthorize} 在方法级校验，
 * 与前端菜单隐藏共同构成双重防护。</p>
 */
@Tag(name = "20-文章管理(后台)", description = "文章新增、编辑、逻辑删除、分页查询与状态切换")
@RestController
@RequestMapping("/api/admin/articles")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CONTENT_ADMIN')")
public class ArticleAdminController {

    private final ArticleService articleService;

    /**
     * 后台文章分页列表。
     *
     * @param query 关键词、分类、状态、分页参数
     * @return 分页结果（含草稿）
     */
    @Operation(summary = "文章分页列表", description = "可按状态（草稿/已发布）筛选，返回全部未删除文章")
    @GetMapping
    public Result<PageResult<ArticleListVO>> page(@Valid AdminArticleQueryDTO query) {
        return Result.ok(articleService.pageForAdmin(query));
    }

    /**
     * 后台文章详情。
     *
     * @param id 文章ID
     * @return 文章详情（含正文，草稿也可读取）
     */
    @Operation(summary = "文章详情", description = "供后台编辑回显，包含草稿正文，不增加浏览量")
    @GetMapping("/{id}")
    public Result<ArticleDetailVO> detail(
            @Parameter(description = "文章ID", required = true, example = "1")
            @PathVariable @Positive(message = "文章ID必须为正整数") Long id) {
        return Result.ok(articleService.detailForAdmin(id));
    }

    /**
     * 新增文章。
     *
     * @param dto 文章内容
     * @return 新文章ID
     */
    @Operation(summary = "新增文章", description = "作者留空时自动填充当前操作人；直接发布时自动补发布时间")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody ArticleSaveDTO dto) {
        return Result.ok("新增成功", articleService.create(dto));
    }

    /**
     * 编辑文章。
     *
     * @param id  文章ID
     * @param dto 文章内容
     * @return 操作结果
     */
    @Operation(summary = "编辑文章", description = "按ID全量更新文章内容，文章不存在时返回 404")
    @PutMapping("/{id}")
    public Result<Void> update(
            @Parameter(description = "文章ID", required = true, example = "1")
            @PathVariable @Positive(message = "文章ID必须为正整数") Long id,
            @Valid @RequestBody ArticleSaveDTO dto) {
        articleService.update(id, dto);
        return Result.ok("修改成功", null);
    }

    /**
     * 逻辑删除文章。
     *
     * @param id 文章ID
     * @return 操作结果
     */
    @Operation(summary = "删除文章", description = "逻辑删除（is_deleted 置 1），数据不做物理清除")
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @Parameter(description = "文章ID", required = true, example = "1")
            @PathVariable @Positive(message = "文章ID必须为正整数") Long id) {
        articleService.delete(id);
        return Result.ok("删除成功", null);
    }

    /**
     * 状态切换（草稿 ⇄ 已发布）。
     *
     * @param id  文章ID
     * @param dto 目标状态
     * @return 操作结果
     */
    @Operation(summary = "文章状态切换", description = "在草稿(0)与已发布(1)之间切换，首次发布自动补发布时间")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(
            @Parameter(description = "文章ID", required = true, example = "1")
            @PathVariable @Positive(message = "文章ID必须为正整数") Long id,
            @Valid @RequestBody ArticleStatusDTO dto) {
        articleService.updateStatus(id, dto.getStatus());
        return Result.ok("状态更新成功", null);
    }
}
