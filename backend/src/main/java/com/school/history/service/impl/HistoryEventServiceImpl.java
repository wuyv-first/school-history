package com.school.history.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.PageResult;
import com.school.history.common.result.ResultCode;
import com.school.history.dto.HistoryEventQueryDTO;
import com.school.history.dto.HistoryEventSaveDTO;
import com.school.history.entity.HistoryEvent;
import com.school.history.mapper.HistoryEventMapper;
import com.school.history.service.HistoryEventService;
import com.school.history.utils.SecurityUtils;
import com.school.history.vo.HistoryEventVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 校史大事记业务实现。
 *
 * <p>核心规则：</p>
 * <ol>
 *   <li>前台只能读取 status=1（展示中）的事件，隐藏与逻辑删除数据统一按"不存在"处理；</li>
 *   <li>列表按年份、月份倒序展示时间轴，同月内按 sort 升序；</li>
 *   <li>新增/编辑/删除均校验数据是否存在，删除只做逻辑删除。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HistoryEventServiceImpl implements HistoryEventService {

    /** 状态：展示 */
    private static final int STATUS_VISIBLE = 1;

    private final HistoryEventMapper historyEventMapper;

    @Override
    public PageResult<HistoryEventVO> pageForPublic(HistoryEventQueryDTO query) {
        Page<HistoryEvent> page = new Page<>(query.getPageNum(), query.getPageSize());
        // 前台强制只查展示中，忽略任何状态入参
        IPage<HistoryEvent> result = historyEventMapper.selectPage(page, buildWrapper(query, STATUS_VISIBLE));
        return toPageResult(result);
    }

    @Override
    public HistoryEventVO detailForPublic(Long id) {
        HistoryEvent entity = historyEventMapper.selectById(id);
        // 不存在、已逻辑删除、非展示状态统一按"不存在"处理
        if (entity == null || !Integer.valueOf(STATUS_VISIBLE).equals(entity.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "大事记不存在或未展示");
        }
        return toVO(entity);
    }

    @Override
    public PageResult<HistoryEventVO> pageForAdmin(HistoryEventQueryDTO query) {
        Page<HistoryEvent> page = new Page<>(query.getPageNum(), query.getPageSize());
        IPage<HistoryEvent> result = historyEventMapper.selectPage(page, buildWrapper(query, query.getStatus()));
        return toPageResult(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(HistoryEventSaveDTO dto) {
        HistoryEvent entity = new HistoryEvent();
        BeanUtils.copyProperties(dto, entity);
        entity.setIsDeleted(0);
        historyEventMapper.insert(entity);
        log.info("新增大事记 | id={} | title={} | 操作人={}", entity.getId(), entity.getTitle(),
                SecurityUtils.getCurrentUsername());
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, HistoryEventSaveDTO dto) {
        getExisting(id);

        HistoryEvent entity = new HistoryEvent();
        BeanUtils.copyProperties(dto, entity);
        entity.setId(id);
        historyEventMapper.updateById(entity);
        log.info("编辑大事记 | id={} | title={} | 操作人={}", id, dto.getTitle(), SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getExisting(id);
        // 逻辑删除：MP 将 SQL 改写为 UPDATE history_event SET is_deleted = 1 WHERE id = ?
        historyEventMapper.deleteById(id);
        log.info("逻辑删除大事记 | id={} | 操作人={}", id, SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        HistoryEvent existing = getExisting(id);
        // 状态未变化时直接返回，保证接口幂等
        if (existing.getStatus() != null && existing.getStatus().equals(status)) {
            return;
        }
        HistoryEvent entity = new HistoryEvent();
        entity.setId(id);
        entity.setStatus(status);
        historyEventMapper.updateById(entity);
        log.info("切换大事记状态 | id={} | {} -> {} | 操作人={}", id, existing.getStatus(), status,
                SecurityUtils.getCurrentUsername());
    }

    /**
     * 构建列表查询条件，status 为 null 表示不限状态（仅后台）。
     */
    private LambdaQueryWrapper<HistoryEvent> buildWrapper(HistoryEventQueryDTO query, Integer status) {
        LambdaQueryWrapper<HistoryEvent> wrapper = new LambdaQueryWrapper<>();
        String keyword = trimToNull(query.getKeyword());
        if (keyword != null) {
            wrapper.and(w -> w.like(HistoryEvent::getTitle, keyword)
                    .or().like(HistoryEvent::getDescription, keyword));
        }
        wrapper.eq(query.getYear() != null, HistoryEvent::getYear, query.getYear());
        wrapper.eq(status != null, HistoryEvent::getStatus, status);
        // 时间轴倒序：年份、月份降序，同月内按排序值升序
        wrapper.orderByDesc(HistoryEvent::getYear)
                .orderByDesc(HistoryEvent::getMonth)
                .orderByAsc(HistoryEvent::getSort)
                .orderByAsc(HistoryEvent::getId);
        return wrapper;
    }

    /**
     * 查询未删除的事件，不存在直接抛业务异常（404）。
     */
    private HistoryEvent getExisting(Long id) {
        HistoryEvent existing = historyEventMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "大事记不存在或已删除");
        }
        return existing;
    }

    /**
     * 实体分页转视图分页。
     */
    private PageResult<HistoryEventVO> toPageResult(IPage<HistoryEvent> result) {
        return new PageResult<>(result.getRecords().stream().map(this::toVO).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * 实体转视图对象。
     */
    private HistoryEventVO toVO(HistoryEvent entity) {
        HistoryEventVO vo = new HistoryEventVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }

    /**
     * 关键词归一化：去空格，空串转 null。
     */
    private String trimToNull(String keyword) {
        if (keyword == null) {
            return null;
        }
        String trimmed = keyword.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
