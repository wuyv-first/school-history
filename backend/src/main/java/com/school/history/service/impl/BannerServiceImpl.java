package com.school.history.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.PageResult;
import com.school.history.common.result.ResultCode;
import com.school.history.dto.BannerQueryDTO;
import com.school.history.dto.BannerSaveDTO;
import com.school.history.entity.Banner;
import com.school.history.mapper.BannerMapper;
import com.school.history.service.BannerService;
import com.school.history.utils.SecurityUtils;
import com.school.history.vo.BannerVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 首页轮播图业务实现。
 *
 * <p>核心规则：前台只读取 status=1（展示中）的轮播图；新增/编辑/删除均校验数据是否存在，删除只做逻辑删除。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BannerServiceImpl implements BannerService {

    /** 状态：展示 */
    private static final int STATUS_VISIBLE = 1;

    private final BannerMapper bannerMapper;

    @Override
    public PageResult<BannerVO> pageForPublic(BannerQueryDTO query) {
        Page<Banner> page = new Page<>(query.getPageNum(), query.getPageSize());
        // 前台强制只查展示中，忽略任何状态入参
        IPage<Banner> result = bannerMapper.selectPage(page, buildWrapper(query, STATUS_VISIBLE));
        return toPageResult(result);
    }

    @Override
    public BannerVO detailForPublic(Long id) {
        Banner entity = bannerMapper.selectById(id);
        if (entity == null || !Integer.valueOf(STATUS_VISIBLE).equals(entity.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "轮播图不存在或未展示");
        }
        return toVO(entity);
    }

    @Override
    public PageResult<BannerVO> pageForAdmin(BannerQueryDTO query) {
        Page<Banner> page = new Page<>(query.getPageNum(), query.getPageSize());
        IPage<Banner> result = bannerMapper.selectPage(page, buildWrapper(query, query.getStatus()));
        return toPageResult(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(BannerSaveDTO dto) {
        Banner entity = new Banner();
        BeanUtils.copyProperties(dto, entity);
        entity.setIsDeleted(0);
        bannerMapper.insert(entity);
        log.info("新增轮播图 | id={} | title={} | 操作人={}", entity.getId(), entity.getTitle(),
                SecurityUtils.getCurrentUsername());
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, BannerSaveDTO dto) {
        getExisting(id);

        Banner entity = new Banner();
        BeanUtils.copyProperties(dto, entity);
        entity.setId(id);
        bannerMapper.updateById(entity);
        log.info("编辑轮播图 | id={} | title={} | 操作人={}", id, dto.getTitle(), SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getExisting(id);
        bannerMapper.deleteById(id);
        log.info("逻辑删除轮播图 | id={} | 操作人={}", id, SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        Banner existing = getExisting(id);
        // 状态未变化时直接返回，保证接口幂等
        if (existing.getStatus() != null && existing.getStatus().equals(status)) {
            return;
        }
        Banner entity = new Banner();
        entity.setId(id);
        entity.setStatus(status);
        bannerMapper.updateById(entity);
        log.info("切换轮播图状态 | id={} | {} -> {} | 操作人={}", id, existing.getStatus(), status,
                SecurityUtils.getCurrentUsername());
    }

    /**
     * 构建列表查询条件，status 为 null 表示不限状态（仅后台）。
     */
    private LambdaQueryWrapper<Banner> buildWrapper(BannerQueryDTO query, Integer status) {
        LambdaQueryWrapper<Banner> wrapper = new LambdaQueryWrapper<>();
        String keyword = trimToNull(query.getKeyword());
        wrapper.like(keyword != null, Banner::getTitle, keyword);
        wrapper.eq(status != null, Banner::getStatus, status);
        wrapper.orderByAsc(Banner::getSort).orderByAsc(Banner::getId);
        return wrapper;
    }

    /**
     * 查询未删除的轮播图，不存在直接抛业务异常（404）。
     */
    private Banner getExisting(Long id) {
        Banner existing = bannerMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "轮播图不存在或已删除");
        }
        return existing;
    }

    /**
     * 实体分页转视图分页。
     */
    private PageResult<BannerVO> toPageResult(IPage<Banner> result) {
        return new PageResult<>(result.getRecords().stream().map(this::toVO).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * 实体转视图对象。
     */
    private BannerVO toVO(Banner entity) {
        BannerVO vo = new BannerVO();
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
