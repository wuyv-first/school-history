package com.school.history.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.school.history.entity.HistoryEvent;

/**
 * 大事记数据访问层。
 *
 * <p>分页条件全部由 MyBatis-Plus 条件构造器完成，无需额外 XML。</p>
 */
public interface HistoryEventMapper extends BaseMapper<HistoryEvent> {
}
