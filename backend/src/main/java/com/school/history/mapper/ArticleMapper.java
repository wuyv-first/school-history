package com.school.history.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.school.history.entity.Article;
import com.school.history.vo.ArticleDetailVO;
import com.school.history.vo.ArticleListVO;
import org.apache.ibatis.annotations.Param;

/**
 * 文章数据访问层。
 *
 * <p>单表增删改查继承 {@link BaseMapper}（自动带逻辑删除条件）；
 * 需要关联分类名称的分页/详情/浏览量自增走 {@code resources/mapper/ArticleMapper.xml}。</p>
 */
public interface ArticleMapper extends BaseMapper<Article> {

    /**
     * 文章分页查询（关联分类名称）。
     *
     * @param page       分页对象
     * @param keyword    标题/摘要关键词，可为空
     * @param categoryId 分类ID，可为空
     * @param status     状态过滤，为空表示全部（前台固定传 1）
     * @return 分页结果
     */
    IPage<ArticleListVO> selectArticlePage(IPage<ArticleListVO> page,
                                           @Param("keyword") String keyword,
                                           @Param("categoryId") Long categoryId,
                                           @Param("status") Integer status);

    /**
     * 查询文章详情（含分类名称）。
     *
     * @param id 文章ID
     * @return 详情，不存在或已逻辑删除时返回 null
     */
    ArticleDetailVO selectArticleDetail(@Param("id") Long id);

    /**
     * 浏览量自增（数据库侧原子累加，避免并发覆盖）。
     *
     * @param id 文章ID
     * @return 影响行数
     */
    int increaseViewCount(@Param("id") Long id);
}
