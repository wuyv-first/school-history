package com.school.history.service;

import com.school.history.common.result.PageResult;
import com.school.history.dto.AdminArticleQueryDTO;
import com.school.history.dto.ArticleQueryDTO;
import com.school.history.dto.ArticleSaveDTO;
import com.school.history.vo.ArticleDetailVO;
import com.school.history.vo.ArticleListVO;

/**
 * 文章资讯业务接口。
 *
 * <p>前台只暴露已发布数据；后台由内容管理员及以上角色维护，删除一律为逻辑删除。</p>
 */
public interface ArticleService {

    /**
     * 前台文章分页列表（仅已发布，支持关键词与分类筛选）。
     */
    PageResult<ArticleListVO> pageForPublic(ArticleQueryDTO query);

    /**
     * 前台文章详情（仅已发布；浏览量 +1）。
     */
    ArticleDetailVO detailForPublic(Long id);

    /**
     * 后台文章详情（含草稿，用于编辑回显）。
     */
    ArticleDetailVO detailForAdmin(Long id);

    /**
     * 后台文章分页列表（可按状态筛选，含草稿）。
     */
    PageResult<ArticleListVO> pageForAdmin(AdminArticleQueryDTO query);

    /**
     * 新增文章，返回主键。
     */
    Long create(ArticleSaveDTO dto);

    /**
     * 编辑文章。
     */
    void update(Long id, ArticleSaveDTO dto);

    /**
     * 逻辑删除文章。
     */
    void delete(Long id);

    /**
     * 状态切换：草稿 ⇄ 已发布；首次发布自动补发布时间。
     */
    void updateStatus(Long id, Integer status);
}
