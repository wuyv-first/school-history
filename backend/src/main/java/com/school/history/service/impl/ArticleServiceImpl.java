package com.school.history.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.PageResult;
import com.school.history.common.result.ResultCode;
import com.school.history.dto.AdminArticleQueryDTO;
import com.school.history.dto.ArticleQueryDTO;
import com.school.history.dto.ArticleSaveDTO;
import com.school.history.entity.Article;
import com.school.history.mapper.ArticleMapper;
import com.school.history.service.ArticleService;
import com.school.history.service.CategoryService;
import com.school.history.utils.SecurityUtils;
import com.school.history.vo.ArticleDetailVO;
import com.school.history.vo.ArticleListVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 文章资讯业务实现。
 *
 * <p>核心规则：</p>
 * <ol>
 *   <li>前台只能读取 status=1（已发布）的文章，草稿与逻辑删除数据一律返回 404；</li>
 *   <li>新增/编辑/删除均校验数据是否存在；删除只做逻辑删除；</li>
 *   <li>作者留空时自动填充当前操作人，首次发布自动补 publish_time。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleServiceImpl implements ArticleService {

    /** 状态：草稿 */
    private static final int STATUS_DRAFT = 0;

    /** 状态：已发布 */
    private static final int STATUS_PUBLISHED = 1;

    private final ArticleMapper articleMapper;

    private final CategoryService categoryService;

    @Override
    public PageResult<ArticleListVO> pageForPublic(ArticleQueryDTO query) {
        Page<ArticleListVO> page = new Page<>(query.getPageNum(), query.getPageSize());
        // 前台强制只查已发布，忽略任何状态入参
        IPage<ArticleListVO> result = articleMapper.selectArticlePage(
                page, trimToNull(query.getKeyword()), query.getCategoryId(), STATUS_PUBLISHED);
        return PageResult.of(result);
    }

    @Override
    public ArticleDetailVO detailForPublic(Long id) {
        ArticleDetailVO detail = articleMapper.selectArticleDetail(id);
        // 不存在、已逻辑删除、非已发布状态统一按"不存在"处理，避免暴露草稿内容
        if (detail == null || !Integer.valueOf(STATUS_PUBLISHED).equals(detail.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在或未发布");
        }
        // 浏览量在数据库侧原子自增，返回给前端的值同步 +1
        articleMapper.increaseViewCount(id);
        detail.setViewCount(detail.getViewCount() == null ? 1 : detail.getViewCount() + 1);
        return detail;
    }

    @Override
    public ArticleDetailVO detailForAdmin(Long id) {
        ArticleDetailVO detail = articleMapper.selectArticleDetail(id);
        if (detail == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在或已删除");
        }
        return detail;
    }

    @Override
    public PageResult<ArticleListVO> pageForAdmin(AdminArticleQueryDTO query) {
        Page<ArticleListVO> page = new Page<>(query.getPageNum(), query.getPageSize());
        IPage<ArticleListVO> result = articleMapper.selectArticlePage(
                page, trimToNull(query.getKeyword()), query.getCategoryId(), query.getStatus());
        return PageResult.of(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ArticleSaveDTO dto) {
        checkCategory(dto.getCategoryId());

        Article entity = new Article();
        BeanUtils.copyProperties(dto, entity);
        entity.setViewCount(0);
        entity.setIsTop(dto.getIsTop() == null ? 0 : dto.getIsTop());
        entity.setIsDeleted(0);
        // 作者留空时填充当前操作人，保证内容可追溯
        if (entity.getAuthor() == null || entity.getAuthor().isBlank()) {
            entity.setAuthor(SecurityUtils.getCurrentUsername());
        }
        // 直接以已发布状态创建时，补发布时间
        if (STATUS_PUBLISHED == dto.getStatus()) {
            entity.setPublishTime(LocalDateTime.now());
        }
        articleMapper.insert(entity);
        log.info("新增文章 | id={} | title={} | 操作人={}", entity.getId(), entity.getTitle(),
                SecurityUtils.getCurrentUsername());
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ArticleSaveDTO dto) {
        Article existing = getExisting(id);
        checkCategory(dto.getCategoryId());

        Article entity = new Article();
        BeanUtils.copyProperties(dto, entity);
        entity.setId(id);
        // 置顶标记未传时保持原值，避免编辑覆盖为 0
        if (dto.getIsTop() == null) {
            entity.setIsTop(existing.getIsTop());
        }
        // 首次由草稿转为发布时补发布时间；已发布过则保留原发布时间
        if (STATUS_PUBLISHED == dto.getStatus() && existing.getPublishTime() == null) {
            entity.setPublishTime(LocalDateTime.now());
        }
        articleMapper.updateById(entity);
        log.info("编辑文章 | id={} | title={} | 操作人={}", id, dto.getTitle(), SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getExisting(id);
        // 逻辑删除：MP 将 SQL 改写为 UPDATE article SET is_deleted = 1 WHERE id = ?
        articleMapper.deleteById(id);
        log.info("逻辑删除文章 | id={} | 操作人={}", id, SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        Article existing = getExisting(id);
        // 状态未变化时直接返回，保证接口幂等
        if (existing.getStatus() != null && existing.getStatus().equals(status)) {
            return;
        }
        Article entity = new Article();
        entity.setId(id);
        entity.setStatus(status);
        if (STATUS_PUBLISHED == status && existing.getPublishTime() == null) {
            entity.setPublishTime(LocalDateTime.now());
        }
        articleMapper.updateById(entity);
        log.info("切换文章状态 | id={} | {} -> {} | 操作人={}", id,
                existing.getStatus() == null ? STATUS_DRAFT : existing.getStatus(), status,
                SecurityUtils.getCurrentUsername());
    }

    /**
     * 查询未删除的文章，不存在直接抛业务异常（404）。
     */
    private Article getExisting(Long id) {
        Article existing = articleMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在或已删除");
        }
        return existing;
    }

    /**
     * 校验分类是否存在，防止写入孤立分类引用。
     */
    private void checkCategory(Long categoryId) {
        if (!categoryService.existsById(categoryId)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "所选分类不存在或已删除");
        }
    }

    /**
     * 关键词归一化：去空格，空串转 null，避免 SQL 中出现 LIKE '%%' 无谓条件。
     */
    private String trimToNull(String keyword) {
        if (keyword == null) {
            return null;
        }
        String trimmed = keyword.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
