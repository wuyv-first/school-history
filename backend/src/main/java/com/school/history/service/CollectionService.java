package com.school.history.service;

import com.school.history.common.result.PageResult;
import com.school.history.dto.CollectionAddDTO;
import com.school.history.dto.CollectionQueryDTO;
import com.school.history.vo.CollectionVO;

/**
 * 用户收藏业务接口。
 *
 * <p>收藏属于个人数据：所有读写都以 token 中的 userId 为准，不支持查看或取消他人收藏。</p>
 */
public interface CollectionService {

    /**
     * 收藏文章 / 图片 / 时间轴事件；重复收藏时返回已有记录ID（幂等）。
     */
    Long add(CollectionAddDTO dto);

    /**
     * 取消收藏（逻辑删除），非本人记录返回 403。
     */
    void cancel(Long id);

    /**
     * 我的收藏分页，可按键目标类型筛选，并回填目标标题与主图。
     */
    PageResult<CollectionVO> pageMine(CollectionQueryDTO query);

    /**
     * 判断当前用户是否已收藏指定目标，用于详情页收藏按钮状态回显。
     */
    boolean isCollected(String targetType, Long targetId);
}
