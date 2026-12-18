package com.school.history.service;

import com.school.history.common.result.PageResult;
import com.school.history.dto.HistoryEventQueryDTO;
import com.school.history.dto.HistoryEventSaveDTO;
import com.school.history.vo.HistoryEventVO;

/**
 * 校史大事记业务接口。
 *
 * <p>前台只读取展示中的事件；后台由内容管理员及以上角色维护全部状态数据。</p>
 */
public interface HistoryEventService {

    /**
     * 前台分页列表，仅返回展示中的事件。
     */
    PageResult<HistoryEventVO> pageForPublic(HistoryEventQueryDTO query);

    /**
     * 前台详情，不存在或未展示时返回 404。
     */
    HistoryEventVO detailForPublic(Long id);

    /**
     * 后台分页列表，支持全部状态筛选。
     */
    PageResult<HistoryEventVO> pageForAdmin(HistoryEventQueryDTO query);

    /**
     * 新增大事记，返回主键。
     */
    Long create(HistoryEventSaveDTO dto);

    /**
     * 编辑大事记。
     */
    void update(Long id, HistoryEventSaveDTO dto);

    /**
     * 逻辑删除大事记。
     */
    void delete(Long id);

    /**
     * 状态切换（展示 ⇄ 隐藏）。
     */
    void updateStatus(Long id, Integer status);
}
