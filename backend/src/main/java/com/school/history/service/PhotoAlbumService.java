package com.school.history.service;

import com.school.history.common.result.PageResult;
import com.school.history.dto.PhotoAlbumQueryDTO;
import com.school.history.dto.PhotoAlbumSaveDTO;
import com.school.history.vo.PhotoAlbumVO;

/**
 * 影像相册业务接口。
 *
 * <p>相册是照片的分组容器：前台只读取展示中的相册，后台由内容管理员及以上角色维护。</p>
 */
public interface PhotoAlbumService {

    /**
     * 前台分页列表，仅返回展示中的相册，照片数只统计展示中的照片。
     */
    PageResult<PhotoAlbumVO> pageForPublic(PhotoAlbumQueryDTO query);

    /**
     * 前台相册详情，不存在或未展示时返回 404。
     */
    PhotoAlbumVO detailForPublic(Long id);

    /**
     * 后台分页列表，支持全部状态筛选，照片数统计全部未删除照片。
     */
    PageResult<PhotoAlbumVO> pageForAdmin(PhotoAlbumQueryDTO query);

    /**
     * 新增相册，返回主键。
     */
    Long create(PhotoAlbumSaveDTO dto);

    /**
     * 编辑相册。
     */
    void update(Long id, PhotoAlbumSaveDTO dto);

    /**
     * 逻辑删除相册；相册下存在未删除照片时禁止删除。
     */
    void delete(Long id);

    /**
     * 状态切换（展示 ⇄ 隐藏）。
     */
    void updateStatus(Long id, Integer status);

    /**
     * 判断相册是否存在（未逻辑删除）。
     */
    boolean existsById(Long id);
}
