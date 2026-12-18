package com.school.history.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.ResultCode;
import com.school.history.dto.CategorySaveDTO;
import com.school.history.entity.Article;
import com.school.history.entity.Category;
import com.school.history.mapper.ArticleMapper;
import com.school.history.mapper.CategoryMapper;
import com.school.history.service.CategoryService;
import com.school.history.utils.SecurityUtils;
import com.school.history.vo.CategoryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 文章分类业务实现。
 *
 * <p>核心规则：</p>
 * <ol>
 *   <li>前台只返回启用中的分类；</li>
 *   <li>分类名称唯一，新增/编辑均做重名校验；</li>
 *   <li>分类下存在未删除文章时禁止删除分类，避免产生孤立数据。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    /** 状态：启用 */
    private static final int STATUS_ENABLED = 1;

    private final CategoryMapper categoryMapper;

    private final ArticleMapper articleMapper;

    @Override
    public List<CategoryVO> listForPublic() {
        List<Category> categories = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .eq(Category::getStatus, STATUS_ENABLED)
                .orderByAsc(Category::getSort)
                .orderByAsc(Category::getId));
        return categories.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public List<CategoryVO> listForAdmin(String keyword) {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(Category::getName, keyword.trim());
        }
        wrapper.orderByAsc(Category::getSort).orderByAsc(Category::getId);

        return categoryMapper.selectList(wrapper).stream().map(category -> {
            CategoryVO vo = toVO(category);
            // 分类数量有限（课程设计场景约 3~10 条），逐条统计文章数，避免复杂聚合 SQL
            vo.setArticleCount(articleMapper.selectCount(new LambdaQueryWrapper<Article>()
                    .eq(Article::getCategoryId, category.getId())));
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CategorySaveDTO dto) {
        checkNameDuplicate(dto.getName(), null);

        Category entity = new Category();
        BeanUtils.copyProperties(dto, entity);
        entity.setIsDeleted(0);
        categoryMapper.insert(entity);
        log.info("新增分类 | id={} | name={} | 操作人={}", entity.getId(), entity.getName(),
                SecurityUtils.getCurrentUsername());
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, CategorySaveDTO dto) {
        getExisting(id);
        checkNameDuplicate(dto.getName(), id);

        Category entity = new Category();
        BeanUtils.copyProperties(dto, entity);
        entity.setId(id);
        categoryMapper.updateById(entity);
        log.info("编辑分类 | id={} | name={} | 操作人={}", id, dto.getName(), SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getExisting(id);
        Long articleCount = articleMapper.selectCount(new LambdaQueryWrapper<Article>()
                .eq(Article::getCategoryId, id));
        if (articleCount != null && articleCount > 0) {
            throw new BusinessException("该分类下还有 " + articleCount + " 篇文章，无法删除");
        }
        categoryMapper.deleteById(id);
        log.info("逻辑删除分类 | id={} | 操作人={}", id, SecurityUtils.getCurrentUsername());
    }

    @Override
    public boolean existsById(Long id) {
        if (id == null) {
            return false;
        }
        Long count = categoryMapper.selectCount(new LambdaQueryWrapper<Category>().eq(Category::getId, id));
        return count != null && count > 0;
    }

    /**
     * 查询未删除的分类，不存在直接抛业务异常（404）。
     */
    private Category getExisting(Long id) {
        Category existing = categoryMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在或已删除");
        }
        return existing;
    }

    /**
     * 分类名称重名校验。
     *
     * @param excludeId 编辑时排除自身ID；新增传 null
     */
    private void checkNameDuplicate(String name, Long excludeId) {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<Category>().eq(Category::getName, name);
        if (excludeId != null) {
            wrapper.ne(Category::getId, excludeId);
        }
        Long count = categoryMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BusinessException("分类名称已存在：" + name);
        }
    }

    /**
     * 实体转视图对象。
     */
    private CategoryVO toVO(Category category) {
        CategoryVO vo = new CategoryVO();
        BeanUtils.copyProperties(category, vo);
        return vo;
    }
}
