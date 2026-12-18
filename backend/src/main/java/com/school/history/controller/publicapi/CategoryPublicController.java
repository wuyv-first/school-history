package com.school.history.controller.publicapi;

import com.school.history.common.result.Result;
import com.school.history.service.CategoryService;
import com.school.history.vo.CategoryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 文章分类 · 前台公开接口（无需登录）。
 *
 * <p>用于前台文章列表的分类筛选下拉，只返回启用中的分类。</p>
 */
@Tag(name = "10-文章资讯(前台)", description = "校史文章列表与详情，无需登录")
@RestController
@RequestMapping("/api/public/categories")
@RequiredArgsConstructor
public class CategoryPublicController {

    private final CategoryService categoryService;

    /**
     * 分类列表。
     *
     * @return 启用中的分类，按 sort 升序
     */
    @Operation(summary = "分类列表", description = "仅返回启用中的分类，用于前台筛选下拉")
    @GetMapping
    public Result<List<CategoryVO>> list() {
        return Result.ok(categoryService.listForPublic());
    }
}
