package com.school.history.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.school.history.entity.Category;

/**
 * 文章分类数据访问层。
 *
 * <p>分类为简单字典表，全部查询可由 MyBatis-Plus 条件构造器完成，无需自定义 XML。</p>
 */
public interface CategoryMapper extends BaseMapper<Category> {
}
