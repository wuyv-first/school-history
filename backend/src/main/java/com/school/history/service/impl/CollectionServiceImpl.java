package com.school.history.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.PageResult;
import com.school.history.common.result.ResultCode;
import com.school.history.dto.CollectionAddDTO;
import com.school.history.dto.CollectionQueryDTO;
import com.school.history.entity.Article;
import com.school.history.entity.HistoryEvent;
import com.school.history.entity.Photo;
import com.school.history.entity.UserCollection;
import com.school.history.mapper.ArticleMapper;
import com.school.history.mapper.HistoryEventMapper;
import com.school.history.mapper.PhotoMapper;
import com.school.history.mapper.UserCollectionMapper;
import com.school.history.service.CollectionService;
import com.school.history.utils.SecurityUtils;
import com.school.history.vo.CollectionVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 用户收藏业务实现。
 *
 * <p>核心规则：</p>
 * <ol>
 *   <li>收藏目标必须是前台可见的数据（文章已发布 / 照片展示中 / 时间轴展示中），否则按不存在处理；</li>
 *   <li>uk_user_target 唯一键决定同一目标只能有一条收藏记录：重复收藏直接返回已有ID，
 *       已取消的收藏通过 {@link UserCollectionMapper#reviveById(Long)} 复活，避免唯一键冲突；</li>
 *   <li>查询、取消均校验数据归属，非本人记录返回 403。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CollectionServiceImpl implements CollectionService {

    /** 目标类型：文章 */
    private static final String TYPE_ARTICLE = "ARTICLE";

    /** 目标类型：图片 */
    private static final String TYPE_PHOTO = "PHOTO";

    /** 目标类型：时间轴事件 */
    private static final String TYPE_EVENT = "EVENT";

    /** 状态：前台可见 */
    private static final int STATUS_VISIBLE = 1;

    private final UserCollectionMapper userCollectionMapper;

    private final ArticleMapper articleMapper;

    private final PhotoMapper photoMapper;

    private final HistoryEventMapper historyEventMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(CollectionAddDTO dto) {
        Long userId = currentUserId();
        String targetType = dto.getTargetType();
        checkTargetVisible(targetType, dto.getTargetId());

        // 已存在收藏记录（含已取消）时直接复用，保证唯一键不冲突
        Long existingId = userCollectionMapper.selectIdIncludingDeleted(userId, targetType, dto.getTargetId());
        if (existingId != null) {
            userCollectionMapper.reviveById(existingId);
            log.info("收藏已存在，复用记录 | id={} | userId={} | {}#{}", existingId, userId, targetType,
                    dto.getTargetId());
            return existingId;
        }

        UserCollection entity = new UserCollection();
        entity.setUserId(userId);
        entity.setTargetType(targetType);
        entity.setTargetId(dto.getTargetId());
        entity.setIsDeleted(0);
        userCollectionMapper.insert(entity);
        log.info("新增收藏 | id={} | userId={} | {}#{} | 操作人={}", entity.getId(), userId, targetType,
                dto.getTargetId(), SecurityUtils.getCurrentUsername());
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id) {
        Long userId = currentUserId();
        UserCollection existing = userCollectionMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "收藏记录不存在或已取消");
        }
        if (!userId.equals(existing.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作他人的收藏");
        }
        // 逻辑删除即取消收藏，is_deleted 置 1，后续再次收藏会复活该行
        userCollectionMapper.deleteById(id);
        log.info("取消收藏 | id={} | userId={}", id, userId);
    }

    @Override
    public PageResult<CollectionVO> pageMine(CollectionQueryDTO query) {
        Long userId = currentUserId();
        LambdaQueryWrapper<UserCollection> wrapper = new LambdaQueryWrapper<UserCollection>()
                .eq(UserCollection::getUserId, userId)
                .eq(query.getTargetType() != null && !query.getTargetType().isBlank(),
                        UserCollection::getTargetType, query.getTargetType())
                .orderByDesc(UserCollection::getCreateTime)
                .orderByDesc(UserCollection::getId);

        Page<UserCollection> page = new Page<>(query.getPageNum(), query.getPageSize());
        IPage<UserCollection> result = userCollectionMapper.selectPage(page, wrapper);
        List<CollectionVO> vos = result.getRecords().stream().map(this::toVO).toList();
        fillTargetInfo(vos);
        return new PageResult<>(vos, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public boolean isCollected(String targetType, Long targetId) {
        Long userId = currentUserId();
        Long count = userCollectionMapper.selectCount(new LambdaQueryWrapper<UserCollection>()
                .eq(UserCollection::getUserId, userId)
                .eq(UserCollection::getTargetType, targetType)
                .eq(UserCollection::getTargetId, targetId));
        return count != null && count > 0;
    }

    /**
     * 校验收藏目标存在且前台可见，防止收藏下架/不存在的数据。
     */
    private void checkTargetVisible(String targetType, Long targetId) {
        switch (targetType) {
            case TYPE_ARTICLE -> {
                Article article = articleMapper.selectById(targetId);
                if (article == null || !Integer.valueOf(STATUS_VISIBLE).equals(article.getStatus())) {
                    throw new BusinessException(ResultCode.NOT_FOUND, "收藏的文章不存在或未发布");
                }
            }
            case TYPE_PHOTO -> {
                Photo photo = photoMapper.selectById(targetId);
                if (photo == null || !Integer.valueOf(STATUS_VISIBLE).equals(photo.getStatus())) {
                    throw new BusinessException(ResultCode.NOT_FOUND, "收藏的图片不存在或未展示");
                }
            }
            case TYPE_EVENT -> {
                HistoryEvent event = historyEventMapper.selectById(targetId);
                if (event == null || !Integer.valueOf(STATUS_VISIBLE).equals(event.getStatus())) {
                    throw new BusinessException(ResultCode.NOT_FOUND, "收藏的时间轴事件不存在或未展示");
                }
            }
            default -> throw new BusinessException(ResultCode.PARAM_ERROR, "不支持的收藏目标类型");
        }
    }

    /**
     * 批量回填收藏目标的标题与主图，避免逐条查询。
     */
    private void fillTargetInfo(List<CollectionVO> vos) {
        if (vos.isEmpty()) {
            return;
        }
        Map<String, List<CollectionVO>> grouped = vos.stream()
                .collect(Collectors.groupingBy(CollectionVO::getTargetType));

        Map<Long, Article> articles = selectMap(grouped.get(TYPE_ARTICLE), articleMapper::selectBatchIds,
                Article::getId);
        Map<Long, Photo> photos = selectMap(grouped.get(TYPE_PHOTO), photoMapper::selectBatchIds, Photo::getId);
        Map<Long, HistoryEvent> events = selectMap(grouped.get(TYPE_EVENT), historyEventMapper::selectBatchIds,
                HistoryEvent::getId);

        for (CollectionVO vo : vos) {
            switch (vo.getTargetType()) {
                case TYPE_ARTICLE -> {
                    Article article = articles.get(vo.getTargetId());
                    if (article != null) {
                        vo.setTargetTitle(article.getTitle());
                        vo.setTargetImage(article.getCoverUrl());
                    }
                }
                case TYPE_PHOTO -> {
                    Photo photo = photos.get(vo.getTargetId());
                    if (photo != null) {
                        vo.setTargetTitle(photo.getTitle());
                        vo.setTargetImage(photo.getImageUrl());
                    }
                }
                case TYPE_EVENT -> {
                    HistoryEvent event = events.get(vo.getTargetId());
                    if (event != null) {
                        vo.setTargetTitle(event.getTitle());
                        vo.setTargetImage(event.getImageUrl());
                    }
                }
                default -> {
                    // 历史数据中的未知类型不补充标题，前端按类型兜底展示
                }
            }
        }
    }

    /**
     * 按类型分组批量查询，返回 id → 实体 的映射。
     */
    private <T> Map<Long, T> selectMap(List<CollectionVO> items,
                                       Function<List<Long>, List<T>> batchLoader,
                                       Function<T, Long> idGetter) {
        if (items == null || items.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = items.stream().map(CollectionVO::getTargetId).distinct().toList();
        return batchLoader.apply(ids).stream()
                .collect(Collectors.toMap(idGetter, Function.identity(), (a, b) -> a));
    }

    /**
     * 实体转视图对象。
     */
    private CollectionVO toVO(UserCollection entity) {
        CollectionVO vo = new CollectionVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }

    /**
     * 获取当前登录用户ID，未登录直接抛 401。
     */
    private Long currentUserId() {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return userId;
    }
}
