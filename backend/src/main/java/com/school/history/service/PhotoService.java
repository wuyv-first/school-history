package com.school.history.service;

import com.school.history.common.result.PageResult;
import com.school.history.dto.PhotoQueryDTO;
import com.school.history.dto.PhotoSaveDTO;
import com.school.history.vo.PhotoVO;

/**
 * 影像照片业务接口。
 *
 * <p>照片归属相册：前台只能看到展示中相册下的展示中照片；后台可跨相册查看全部状态数据。</p>
 */
public interface PhotoService {

    /**
     * 前台分页列表，仅返回展示中相册内的展示中照片。
     */
    PageResult<PhotoVO> pageForPublic(PhotoQueryDTO query);

    /**
     * 前台照片详情，照片或其所属相册未展示时返回 404。
     */
    PhotoVO detailForPublic(Long id);

    /**
     * 后台分页列表，支持按相册与全部状态筛选。
     */
    PageResult<PhotoVO> pageForAdmin(PhotoQueryDTO query);

    /**
     * 新增照片，返回主键。
     */
    Long create(PhotoSaveDTO dto);

    /**
     * 编辑照片。
     */
    void update(Long id, PhotoSaveDTO dto);

    /**
     * 逻辑删除照片。
     */
    void delete(Long id);

    /**
     * 状态切换（展示 ⇄ 隐藏）。
     */
    void updateStatus(Long id, Integer status);
}
