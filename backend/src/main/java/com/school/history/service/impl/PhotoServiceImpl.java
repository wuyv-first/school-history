package com.school.history.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.PageResult;
import com.school.history.common.result.ResultCode;
import com.school.history.dto.PhotoQueryDTO;
import com.school.history.dto.PhotoSaveDTO;
import com.school.history.entity.Photo;
import com.school.history.entity.PhotoAlbum;
import com.school.history.mapper.PhotoAlbumMapper;
import com.school.history.mapper.PhotoMapper;
import com.school.history.service.PhotoAlbumService;
import com.school.history.service.PhotoService;
import com.school.history.utils.SecurityUtils;
import com.school.history.vo.PhotoVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 影像照片业务实现。
 *
 * <p>核心规则：</p>
 * <ol>
 *   <li>前台只返回展示中相册下的展示中照片，隐藏相册会整体下架其照片；</li>
 *   <li>新增/编辑照片必须校验归属相册存在，防止写入孤立数据；</li>
 *   <li>列表/详情通过相册ID批量回填相册名称，避免逐条查询。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PhotoServiceImpl implements PhotoService {

    /** 状态：展示 */
    private static final int STATUS_VISIBLE = 1;

    private final PhotoMapper photoMapper;

    private final PhotoAlbumMapper photoAlbumMapper;

    private final PhotoAlbumService photoAlbumService;

    @Override
    public PageResult<PhotoVO> pageForPublic(PhotoQueryDTO query) {
        // 先取展示中的相册，前台照片必须落在这些相册内
        List<Long> visibleAlbumIds = photoAlbumMapper.selectList(new LambdaQueryWrapper<PhotoAlbum>()
                        .select(PhotoAlbum::getId)
                        .eq(PhotoAlbum::getStatus, STATUS_VISIBLE))
                .stream().map(PhotoAlbum::getId).toList();
        if (visibleAlbumIds.isEmpty()) {
            return PageResult.empty();
        }
        if (query.getAlbumId() != null && !visibleAlbumIds.contains(query.getAlbumId())) {
            // 指定相册已隐藏时按空结果处理，避免暴露隐藏相册内容
            return PageResult.empty();
        }

        LambdaQueryWrapper<Photo> wrapper = buildWrapper(query, STATUS_VISIBLE);
        if (query.getAlbumId() == null) {
            wrapper.in(Photo::getAlbumId, visibleAlbumIds);
        }
        Page<Photo> page = new Page<>(query.getPageNum(), query.getPageSize());
        IPage<Photo> result = photoMapper.selectPage(page, wrapper);
        return toPageResult(result);
    }

    @Override
    public PhotoVO detailForPublic(Long id) {
        Photo entity = photoMapper.selectById(id);
        if (entity == null || !Integer.valueOf(STATUS_VISIBLE).equals(entity.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "照片不存在或未展示");
        }
        PhotoAlbum album = photoAlbumMapper.selectById(entity.getAlbumId());
        // 相册已删除或已隐藏时，照片同样对前台不可见
        if (album == null || !Integer.valueOf(STATUS_VISIBLE).equals(album.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "照片不存在或未展示");
        }
        return toVO(entity, album.getName());
    }

    @Override
    public PageResult<PhotoVO> pageForAdmin(PhotoQueryDTO query) {
        Page<Photo> page = new Page<>(query.getPageNum(), query.getPageSize());
        IPage<Photo> result = photoMapper.selectPage(page, buildWrapper(query, query.getStatus()));
        return toPageResult(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(PhotoSaveDTO dto) {
        checkAlbum(dto.getAlbumId());

        Photo entity = new Photo();
        BeanUtils.copyProperties(dto, entity);
        entity.setIsDeleted(0);
        photoMapper.insert(entity);
        log.info("新增照片 | id={} | albumId={} | 操作人={}", entity.getId(), entity.getAlbumId(),
                SecurityUtils.getCurrentUsername());
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, PhotoSaveDTO dto) {
        getExisting(id);
        checkAlbum(dto.getAlbumId());

        Photo entity = new Photo();
        BeanUtils.copyProperties(dto, entity);
        entity.setId(id);
        photoMapper.updateById(entity);
        log.info("编辑照片 | id={} | albumId={} | 操作人={}", id, dto.getAlbumId(),
                SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getExisting(id);
        photoMapper.deleteById(id);
        log.info("逻辑删除照片 | id={} | 操作人={}", id, SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        Photo existing = getExisting(id);
        // 状态未变化时直接返回，保证接口幂等
        if (existing.getStatus() != null && existing.getStatus().equals(status)) {
            return;
        }
        Photo entity = new Photo();
        entity.setId(id);
        entity.setStatus(status);
        photoMapper.updateById(entity);
        log.info("切换照片状态 | id={} | {} -> {} | 操作人={}", id, existing.getStatus(), status,
                SecurityUtils.getCurrentUsername());
    }

    /**
     * 构建列表查询条件，status 为 null 表示不限状态（仅后台）。
     */
    private LambdaQueryWrapper<Photo> buildWrapper(PhotoQueryDTO query, Integer status) {
        LambdaQueryWrapper<Photo> wrapper = new LambdaQueryWrapper<>();
        String keyword = trimToNull(query.getKeyword());
        if (keyword != null) {
            wrapper.and(w -> w.like(Photo::getTitle, keyword)
                    .or().like(Photo::getDescription, keyword));
        }
        wrapper.eq(query.getAlbumId() != null, Photo::getAlbumId, query.getAlbumId());
        wrapper.eq(status != null, Photo::getStatus, status);
        wrapper.orderByAsc(Photo::getSort).orderByAsc(Photo::getId);
        return wrapper;
    }

    /**
     * 查询未删除的照片，不存在直接抛业务异常（404）。
     */
    private Photo getExisting(Long id) {
        Photo existing = photoMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "照片不存在或已删除");
        }
        return existing;
    }

    /**
     * 校验归属相册存在，防止写入孤立照片。
     */
    private void checkAlbum(Long albumId) {
        if (!photoAlbumService.existsById(albumId)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "所选相册不存在或已删除");
        }
    }

    /**
     * 实体分页转视图分页，批量回填相册名称。
     */
    private PageResult<PhotoVO> toPageResult(IPage<Photo> result) {
        List<Photo> records = result.getRecords();
        Map<Long, String> albumNames = loadAlbumNames(records);
        List<PhotoVO> vos = records.stream()
                .map(photo -> toVO(photo, albumNames.get(photo.getAlbumId())))
                .toList();
        return new PageResult<>(vos, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * 一次性查询当前页涉及的全部相册名称，避免逐条 selectById。
     */
    private Map<Long, String> loadAlbumNames(List<Photo> records) {
        List<Long> albumIds = records.stream().map(Photo::getAlbumId).distinct().toList();
        if (albumIds.isEmpty()) {
            return Map.of();
        }
        return photoAlbumMapper.selectBatchIds(albumIds).stream()
                .collect(Collectors.toMap(PhotoAlbum::getId, PhotoAlbum::getName, (a, b) -> a));
    }

    /**
     * 实体转视图对象。
     */
    private PhotoVO toVO(Photo entity, String albumName) {
        PhotoVO vo = new PhotoVO();
        BeanUtils.copyProperties(entity, vo);
        vo.setAlbumName(albumName);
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
