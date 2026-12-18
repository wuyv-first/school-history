package com.school.history.service;

import com.school.history.common.result.PageResult;
import com.school.history.dto.BannerQueryDTO;
import com.school.history.dto.BannerSaveDTO;
import com.school.history.vo.BannerVO;

/**
 * 首页轮播图业务接口。
 *
 * <p>前台只读取展示中的轮播图；后台由内容管理员及以上角色维护。</p>
 */
public interface BannerService {

    /**
     * 前台分页列表，仅返回展示中的轮播图。
     */
    PageResult<BannerVO> pageForPublic(BannerQueryDTO query);

    /**
     * 前台轮播图详情，不存在或未展示时返回 404。
     */
    BannerVO detailForPublic(Long id);

    /**
     * 后台分页列表，支持全部状态筛选。
     */
    PageResult<BannerVO> pageForAdmin(BannerQueryDTO query);

    /**
     * 新增轮播图，返回主键。
     */
    Long create(BannerSaveDTO dto);

    /**
     * 编辑轮播图。
     */
    void update(Long id, BannerSaveDTO dto);

    /**
     * 逻辑删除轮播图。
     */
    void delete(Long id);

    /**
     * 状态切换（展示 ⇄ 隐藏）。
     */
    void updateStatus(Long id, Integer status);
}
