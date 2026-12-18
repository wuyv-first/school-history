package com.school.history.service;

import com.school.history.dto.CategorySaveDTO;
import com.school.history.vo.CategoryVO;

import java.util.List;

/**
 * 文章分类业务接口。
 *
 * <p>分类为内容字典：前台只读启用中的分类，后台由内容管理员维护。</p>
 */
public interface CategoryService {

    /**
     * 前台分类列表（仅启用，按 sort 升序）。
     */
    List<CategoryVO> listForPublic();

    /**
     * 后台分类列表（含停用，可按名称关键词过滤，带该分类下文章数）。
     */
    List<CategoryVO> listForAdmin(String keyword);

    /**
     * 新增分类，返回主键。
     */
    Long create(CategorySaveDTO dto);

    /**
     * 编辑分类。
     */
    void update(Long id, CategorySaveDTO dto);

    /**
     * 逻辑删除分类；分类下存在未删除文章时禁止删除。
     */
    void delete(Long id);

    /**
     * 判断分类是否存在（未逻辑删除）。
     */
    boolean existsById(Long id);
}
