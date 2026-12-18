package com.school.history.service.impl;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.school.history.entity.Article;
import com.school.history.entity.Banner;
import com.school.history.entity.Category;
import com.school.history.entity.Contribution;
import com.school.history.entity.HistoryEvent;
import com.school.history.entity.Message;
import com.school.history.entity.Photo;
import com.school.history.entity.PhotoAlbum;
import com.school.history.entity.SysUser;
import com.school.history.mapper.ArticleMapper;
import com.school.history.mapper.BannerMapper;
import com.school.history.mapper.CategoryMapper;
import com.school.history.mapper.ContributionMapper;
import com.school.history.mapper.HistoryEventMapper;
import com.school.history.mapper.MessageMapper;
import com.school.history.mapper.PhotoAlbumMapper;
import com.school.history.mapper.PhotoMapper;
import com.school.history.mapper.SysUserMapper;
import com.school.history.service.StatisticsService;
import com.school.history.vo.AdminStatisticsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 后台数据概览业务实现。
 *
 * <p>逐表执行 COUNT，逻辑删除条件由 MyBatis-Plus 全局配置自动追加，
 * 因此统计结果与列表可见数据保持一致。</p>
 */
@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {

    /** 已发布状态 */
    private static final int ARTICLE_PUBLISHED = 1;

    /** 审核状态：待审核 */
    private static final int AUDIT_PENDING = 0;

    private final ArticleMapper articleMapper;

    private final CategoryMapper categoryMapper;

    private final HistoryEventMapper historyEventMapper;

    private final PhotoAlbumMapper photoAlbumMapper;

    private final PhotoMapper photoMapper;

    private final BannerMapper bannerMapper;

    private final MessageMapper messageMapper;

    private final ContributionMapper contributionMapper;

    private final SysUserMapper sysUserMapper;

    @Override
    public AdminStatisticsVO overview() {
        AdminStatisticsVO vo = new AdminStatisticsVO();
        vo.setArticleTotal(count(articleMapper));
        vo.setArticlePublished(articleMapper.selectCount(Wrappers.<Article>lambdaQuery()
                .eq(Article::getStatus, ARTICLE_PUBLISHED)));
        vo.setCategoryTotal(count(categoryMapper));
        vo.setHistoryEventTotal(count(historyEventMapper));
        vo.setAlbumTotal(count(photoAlbumMapper));
        vo.setPhotoTotal(count(photoMapper));
        vo.setBannerTotal(count(bannerMapper));
        vo.setMessageTotal(count(messageMapper));
        vo.setMessagePending(messageMapper.selectCount(Wrappers.<Message>lambdaQuery()
                .eq(Message::getAuditStatus, AUDIT_PENDING)));
        vo.setContributionTotal(count(contributionMapper));
        vo.setContributionPending(contributionMapper.selectCount(Wrappers.<Contribution>lambdaQuery()
                .eq(Contribution::getAuditStatus, AUDIT_PENDING)));
        vo.setUserTotal(count(sysUserMapper));
        return vo;
    }

    /**
     * 统计单表未删除数据条数。
     */
    private long count(BaseMapper<?> mapper) {
        Long total = mapper.selectCount(null);
        return total == null ? 0L : total;
    }
}
