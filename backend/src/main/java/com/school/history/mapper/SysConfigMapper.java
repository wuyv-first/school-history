package com.school.history.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.school.history.entity.SysConfig;

/**
 * 系统配置数据访问层。
 *
 * <p>配置为简单键值表，全部查询可由 MyBatis-Plus 条件构造器完成，无需自定义 XML。</p>
 */
public interface SysConfigMapper extends BaseMapper<SysConfig> {
}
