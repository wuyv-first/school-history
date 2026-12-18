package com.school.history.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.PageResult;
import com.school.history.common.result.ResultCode;
import com.school.history.dto.PhotoAlbumQueryDTO;
import com.school.history.dto.PhotoAlbumSaveDTO;
import com.school.history.entity.Photo;
import com.school.history.entity.PhotoAlbum;
import com.school.history.mapper.PhotoAlbumMapper;
import com.school.history.mapper.PhotoMapper;
import com.school.history.service.PhotoAlbumService;
import com.school.history.utils.SecurityUtils;
import com.school.history.vo.PhotoAlbumVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 影像相册业务实现。
 *
 * <p>核心规则：</p>
 * <ol>
 *   <li>前台只能读取 status=1（展示中）的相册；</li>
 *   <li>相册名称唯一，新增/编辑均做重名校验；</li>
 *   <li>相册下存在未删除照片时禁止删除，避免出现孤立照片数据。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PhotoAlbumServiceImpl implements PhotoAlbumService {

    /** 状态：展示 */
    private static final int STATUS_VISIBLE = 1;

    private final PhotoAlbumMapper photoAlbumMapper;

    private final PhotoMapper photoMapper;

    @Override
    public PageResult<PhotoAlbumVO> pageForPublic(PhotoAlbumQueryDTO query) {
        Page<PhotoAlbum> page = new Page<>(query.getPageNum(), query.getPageSize());
        // 前台强制只查展示中，忽略任何状态入参
        IPage<PhotoAlbum> result = photoAlbumMapper.selectPage(page, buildWrapper(query, STATUS_VISIBLE));
        return toPageResult(result, true);
    }

    @Override
    public PhotoAlbumVO detailForPublic(Long id) {
        PhotoAlbum entity = photoAlbumMapper.selectById(id);
        if (entity == null || !Integer.valueOf(STATUS_VISIBLE).equals(entity.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "相册不存在或未展示");
        }
        return toVO(entity, true);
    }

    @Override
    public PageResult<PhotoAlbumVO> pageForAdmin(PhotoAlbumQueryDTO query) {
        Page<PhotoAlbum> page = new Page<>(query.getPageNum(), query.getPageSize());
        IPage<PhotoAlbum> result = photoAlbumMapper.selectPage(page, buildWrapper(query, query.getStatus()));
        return toPageResult(result, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(PhotoAlbumSaveDTO dto) {
        checkNameDuplicate(dto.getName(), null);

        PhotoAlbum entity = new PhotoAlbum();
        BeanUtils.copyProperties(dto, entity);
        entity.setIsDeleted(0);
        photoAlbumMapper.insert(entity);
        log.info("新增相册 | id={} | name={} | 操作人={}", entity.getId(), entity.getName(),
                SecurityUtils.getCurrentUsername());
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, PhotoAlbumSaveDTO dto) {
        getExisting(id);
        checkNameDuplicate(dto.getName(), id);

        PhotoAlbum entity = new PhotoAlbum();
        BeanUtils.copyProperties(dto, entity);
        entity.setId(id);
        photoAlbumMapper.updateById(entity);
        log.info("编辑相册 | id={} | name={} | 操作人={}", id, dto.getName(), SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getExisting(id);
        Long photoCount = photoMapper.selectCount(new LambdaQueryWrapper<Photo>().eq(Photo::getAlbumId, id));
        if (photoCount != null && photoCount > 0) {
            throw new BusinessException("该相册下还有 " + photoCount + " 张照片，无法删除");
        }
        photoAlbumMapper.deleteById(id);
        log.info("逻辑删除相册 | id={} | 操作人={}", id, SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        PhotoAlbum existing = getExisting(id);
        // 状态未变化时直接返回，保证接口幂等
        if (existing.getStatus() != null && existing.getStatus().equals(status)) {
            return;
        }
        PhotoAlbum entity = new PhotoAlbum();
        entity.setId(id);
        entity.setStatus(status);
        photoAlbumMapper.updateById(entity);
        log.info("切换相册状态 | id={} | {} -> {} | 操作人={}", id, existing.getStatus(), status,
                SecurityUtils.getCurrentUsername());
    }

    @Override
    public boolean existsById(Long id) {
        if (id == null) {
            return false;
        }
        Long count = photoAlbumMapper.selectCount(new LambdaQueryWrapper<PhotoAlbum>().eq(PhotoAlbum::getId, id));
        return count != null && count > 0;
    }

    /**
     * 构建列表查询条件，status 为 null 表示不限状态（仅后台）。
     */
    private LambdaQueryWrapper<PhotoAlbum> buildWrapper(PhotoAlbumQueryDTO query, Integer status) {
        LambdaQueryWrapper<PhotoAlbum> wrapper = new LambdaQueryWrapper<>();
        String keyword = trimToNull(query.getKeyword());
        if (keyword != null) {
            wrapper.and(w -> w.like(PhotoAlbum::getName, keyword)
                    .or().like(PhotoAlbum::getDescription, keyword));
        }
        wrapper.eq(status != null, PhotoAlbum::getStatus, status);
        wrapper.orderByAsc(PhotoAlbum::getSort).orderByAsc(PhotoAlbum::getId);
        return wrapper;
    }

    /**
     * 查询未删除的相册，不存在直接抛业务异常（404）。
     */
    private PhotoAlbum getExisting(Long id) {
        PhotoAlbum existing = photoAlbumMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "相册不存在或已删除");
        }
        return existing;
    }

    /**
     * 相册名称重名校验。
     *
     * @param excludeId 编辑时排除自身ID；新增传 null
     */
    private void checkNameDuplicate(String name, Long excludeId) {
        LambdaQueryWrapper<PhotoAlbum> wrapper = new LambdaQueryWrapper<PhotoAlbum>()
                .eq(PhotoAlbum::getName, name);
        if (excludeId != null) {
            wrapper.ne(PhotoAlbum::getId, excludeId);
        }
        Long count = photoAlbumMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BusinessException("相册名称已存在：" + name);
        }
    }

    /**
     * 实体分页转视图分页。
     *
     * @param visibleOnly true 时照片数只统计展示中的照片（前台口径）
     */
    private PageResult<PhotoAlbumVO> toPageResult(IPage<PhotoAlbum> result, boolean visibleOnly) {
        return new PageResult<>(result.getRecords().stream().map(album -> toVO(album, visibleOnly)).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * 实体转视图对象，并统计相册内照片数。
     */
    private PhotoAlbumVO toVO(PhotoAlbum album, boolean visibleOnly) {
        PhotoAlbumVO vo = new PhotoAlbumVO();
        BeanUtils.copyProperties(album, vo);
        LambdaQueryWrapper<Photo> wrapper = new LambdaQueryWrapper<Photo>().eq(Photo::getAlbumId, album.getId());
        if (visibleOnly) {
            wrapper.eq(Photo::getStatus, STATUS_VISIBLE);
        }
        vo.setPhotoCount(photoMapper.selectCount(wrapper));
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
