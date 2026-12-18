package com.school.history.controller.publicapi;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.ArticleQueryDTO;
import com.school.history.service.ArticleService;
import com.school.history.vo.ArticleDetailVO;
import com.school.history.vo.ArticleListVO;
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
 * 文章资讯 · 前台公开接口（无需登录）。
 *
 * <p>只暴露已发布文章（status=1），草稿与已删除数据对前台不可见。</p>
 */
@Tag(name = "10-文章资讯(前台)", description = "校史文章列表与详情，无需登录")
@RestController
@RequestMapping("/api/public/articles")
@RequiredArgsConstructor
@Validated
public class ArticlePublicController {

    private final ArticleService articleService;

    /**
     * 文章分页列表。
     *
     * @param query 关键词、分类、分页参数
     * @return 分页结果
     */
    @Operation(summary = "文章分页列表", description = "仅返回已发布文章，支持关键词（标题/摘要）与分类筛选")
    @GetMapping
    public Result<PageResult<ArticleListVO>> page(@Valid ArticleQueryDTO query) {
        return Result.ok(articleService.pageForPublic(query));
    }

    /**
     * 文章详情。
     *
     * @param id 文章ID
     * @return 文章详情，浏览量自动 +1
     */
    @Operation(summary = "文章详情", description = "仅返回已发布文章，访问后浏览量 +1")
    @GetMapping("/{id}")
    public Result<ArticleDetailVO> detail(
            @Parameter(description = "文章ID", required = true, example = "1")
            @PathVariable @Positive(message = "文章ID必须为正整数") Long id) {
        return Result.ok(articleService.detailForPublic(id));
    }
}
