package com.school.history.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.PageResult;
import com.school.history.common.result.ResultCode;
import com.school.history.dto.ArticleSaveDTO;
import com.school.history.dto.ContributionAuditDTO;
import com.school.history.dto.ContributionQueryDTO;
import com.school.history.dto.ContributionSubmitDTO;
import com.school.history.entity.Contribution;
import com.school.history.entity.SysUser;
import com.school.history.mapper.ContributionMapper;
import com.school.history.mapper.SysUserMapper;
import com.school.history.service.ArticleService;
import com.school.history.service.ContributionService;
import com.school.history.utils.SecurityUtils;
import com.school.history.vo.ContributionVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 校史投稿业务实现。
 *
 * <p>核心规则：</p>
 * <ol>
 *   <li>提交后默认 audit_status=0（待审核），前台只读取 audit_status=1（通过）的投稿；</li>
 *   <li>个人中心的查询/删除以 token 中的 userId 为准，操作他人数据返回 403；已通过的投稿不允许本人删除；</li>
 *   <li>审核通过时可选择转为文章草稿（状态为草稿，仍需走文章发布流程），并把 articleId 回写到投稿记录用于溯源；</li>
 *   <li>联系方式属隐私字段，仅本人与后台可见。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContributionServiceImpl implements ContributionService {

    /** 审核状态：待审核 */
    private static final int AUDIT_PENDING = 0;

    /** 审核状态：通过 */
    private static final int AUDIT_APPROVED = 1;

    /** 审核状态：驳回 */
    private static final int AUDIT_REJECTED = 2;

    /** 转为文章草稿时自动截取的摘要长度 */
    private static final int SUMMARY_LENGTH = 200;

    private final ContributionMapper contributionMapper;

    private final SysUserMapper sysUserMapper;

    private final ArticleService articleService;

    @Override
    public PageResult<ContributionVO> pageForPublic(ContributionQueryDTO query) {
        Page<Contribution> page = new Page<>(query.getPageNum(), query.getPageSize());
        // 前台强制只查审核通过，且不返回联系方式
        IPage<Contribution> result = contributionMapper.selectPage(page,
                buildWrapper(query, AUDIT_APPROVED, null));
        return toPageResult(result, false);
    }

    @Override
    public ContributionVO detailForPublic(Long id) {
        Contribution entity = contributionMapper.selectById(id);
        if (entity == null || !Integer.valueOf(AUDIT_APPROVED).equals(entity.getAuditStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "投稿不存在或未通过审核");
        }
        return toVO(entity, loadUserMap(List.of(entity)), false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submit(ContributionSubmitDTO dto) {
        Long userId = currentUserId();

        Contribution entity = new Contribution();
        entity.setUserId(userId);
        entity.setTitle(dto.getTitle().trim());
        entity.setContent(dto.getContent().trim());
        entity.setContact(trimToNull(dto.getContact()));
        entity.setAttachUrl(trimToNull(dto.getAttachUrl()));
        // 提交即待审核，审核字段留空等待后台处理
        entity.setAuditStatus(AUDIT_PENDING);
        entity.setIsDeleted(0);
        contributionMapper.insert(entity);
        log.info("提交投稿 | id={} | userId={} | title={} | 操作人={}", entity.getId(), userId, entity.getTitle(),
                SecurityUtils.getCurrentUsername());
        return entity.getId();
    }

    @Override
    public PageResult<ContributionVO> pageMine(ContributionQueryDTO query) {
        Long userId = currentUserId();
        Page<Contribution> page = new Page<>(query.getPageNum(), query.getPageSize());
        // 个人中心固定按当前登录用户过滤，前端无法通过参数查看他人投稿
        IPage<Contribution> result = contributionMapper.selectPage(page, buildWrapper(query, null, userId));
        return toPageResult(result, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMine(Long id) {
        Long userId = currentUserId();
        Contribution existing = getExisting(id);
        checkOwner(existing.getUserId(), userId);
        // 审核通过的内容已对前台公开，禁止投稿人自行删除
        if (Integer.valueOf(AUDIT_APPROVED).equals(existing.getAuditStatus())) {
            throw new BusinessException("投稿已通过审核，无法删除");
        }
        contributionMapper.deleteById(id);
        log.info("用户删除自己的投稿 | id={} | userId={}", id, userId);
    }

    @Override
    public PageResult<ContributionVO> pageForAdmin(ContributionQueryDTO query) {
        Page<Contribution> page = new Page<>(query.getPageNum(), query.getPageSize());
        IPage<Contribution> result = contributionMapper.selectPage(page,
                buildWrapper(query, query.getAuditStatus(), null));
        return toPageResult(result, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, ContributionAuditDTO dto) {
        Contribution existing = getExisting(id);
        validateAuditResult(dto);

        Long articleId = existing.getArticleId();
        // 审核通过且要求转文章时生成草稿；已转过文章的投稿不重复生成
        if (Integer.valueOf(AUDIT_APPROVED).equals(dto.getAuditStatus())
                && Boolean.TRUE.equals(dto.getCreateArticle()) && articleId == null) {
            if (dto.getCategoryId() == null) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "转为文章草稿时必须选择分类");
            }
            articleId = articleService.create(buildArticleDraft(existing, dto.getCategoryId()));
            log.info("投稿转为文章草稿 | contributionId={} | articleId={}", id, articleId);
        }

        Contribution entity = new Contribution();
        entity.setId(id);
        entity.setAuditStatus(dto.getAuditStatus());
        entity.setAuditRemark(dto.getAuditRemark());
        entity.setAuditorId(SecurityUtils.getCurrentUserId());
        entity.setAuditTime(LocalDateTime.now());
        entity.setArticleId(articleId);
        contributionMapper.updateById(entity);
        log.info("审核投稿 | id={} | {} -> {} | 审核人={}", id, existing.getAuditStatus(), dto.getAuditStatus(),
                SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getExisting(id);
        contributionMapper.deleteById(id);
        log.info("后台逻辑删除投稿 | id={} | 操作人={}", id, SecurityUtils.getCurrentUsername());
    }

    /**
     * 由投稿内容构造文章草稿（状态固定为草稿，作者标记为校友投稿）。
     */
    private ArticleSaveDTO buildArticleDraft(Contribution contribution, Long categoryId) {
        ArticleSaveDTO article = new ArticleSaveDTO();
        article.setTitle(contribution.getTitle());
        article.setCategoryId(categoryId);
        article.setContent(contribution.getContent());
        article.setSummary(truncate(contribution.getContent(), SUMMARY_LENGTH));
        article.setCoverUrl(contribution.getAttachUrl());
        article.setAuthor("校友投稿");
        article.setStatus(0);
        article.setIsTop(0);
        return article;
    }

    /**
     * 构建列表查询条件。
     *
     * @param status 审核状态，null 表示不限
     * @param userId 用户ID，null 表示不限
     */
    private LambdaQueryWrapper<Contribution> buildWrapper(ContributionQueryDTO query, Integer status, Long userId) {
        LambdaQueryWrapper<Contribution> wrapper = new LambdaQueryWrapper<>();
        String keyword = trimToNull(query.getKeyword());
        if (keyword != null) {
            wrapper.and(w -> w.like(Contribution::getTitle, keyword)
                    .or().like(Contribution::getContent, keyword));
        }
        wrapper.eq(status != null, Contribution::getAuditStatus, status);
        wrapper.eq(userId != null, Contribution::getUserId, userId);
        wrapper.orderByDesc(Contribution::getCreateTime).orderByDesc(Contribution::getId);
        return wrapper;
    }

    /**
     * 查询未删除的投稿，不存在直接抛业务异常（404）。
     */
    private Contribution getExisting(Long id) {
        Contribution existing = contributionMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "投稿不存在或已删除");
        }
        return existing;
    }

    /**
     * 审核参数校验：审核结果只能为通过 / 驳回，驳回时必须填写原因。
     *
     * <p>前端驳回弹窗虽已做必填校验，但接口可被绕过，因此后端必须二次校验。</p>
     *
     * @param dto 审核入参
     */
    private void validateAuditResult(ContributionAuditDTO dto) {
        int auditStatus = dto.getAuditStatus();
        if (auditStatus != AUDIT_APPROVED && auditStatus != AUDIT_REJECTED) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "审核结果只能为通过或驳回");
        }
        if (auditStatus == AUDIT_REJECTED && !StringUtils.hasText(dto.getAuditRemark())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "驳回时必须填写原因");
        }
    }

    /**
     * 数据归属校验：非本人数据统一返回 403。
     */
    private void checkOwner(Long ownerId, Long currentUserId) {
        if (ownerId == null || !ownerId.equals(currentUserId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作他人的投稿");
        }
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

    /**
     * 批量加载投稿用户信息（昵称），避免逐条查询。
     */
    private Map<Long, SysUser> loadUserMap(List<Contribution> records) {
        List<Long> userIds = records.stream().map(Contribution::getUserId).distinct().toList();
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return sysUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, user -> user, (a, b) -> a));
    }

    /**
     * 实体分页转视图分页。
     *
     * @param includeContact true 时返回联系方式（本人与后台）
     */
    private PageResult<ContributionVO> toPageResult(IPage<Contribution> result, boolean includeContact) {
        Map<Long, SysUser> userMap = loadUserMap(result.getRecords());
        List<ContributionVO> vos = result.getRecords().stream()
                .map(item -> toVO(item, userMap, includeContact))
                .toList();
        return new PageResult<>(vos, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * 实体转视图对象。
     */
    private ContributionVO toVO(Contribution entity, Map<Long, SysUser> userMap, boolean includeContact) {
        ContributionVO vo = new ContributionVO();
        BeanUtils.copyProperties(entity, vo);
        if (!includeContact) {
            // 前台公开数据不暴露投稿人联系方式
            vo.setContact(null);
        }
        SysUser user = userMap.get(entity.getUserId());
        if (user != null) {
            vo.setNickname(user.getNickname() == null ? user.getUsername() : user.getNickname());
        }
        return vo;
    }

    /**
     * 按字符数截断文本，用于生成文章摘要。
     */
    private String truncate(String text, int maxLength) {
        if (text == null) {
            return null;
        }
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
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
