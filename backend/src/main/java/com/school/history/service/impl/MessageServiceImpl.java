package com.school.history.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.school.history.common.exception.BusinessException;
import com.school.history.common.result.PageResult;
import com.school.history.common.result.ResultCode;
import com.school.history.dto.MessageAuditDTO;
import com.school.history.dto.MessageQueryDTO;
import com.school.history.dto.MessageSubmitDTO;
import com.school.history.entity.Message;
import com.school.history.entity.SysUser;
import com.school.history.mapper.MessageMapper;
import com.school.history.mapper.SysUserMapper;
import com.school.history.service.MessageService;
import com.school.history.utils.SecurityUtils;
import com.school.history.vo.MessageVO;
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
 * 校友留言业务实现。
 *
 * <p>核心规则：</p>
 * <ol>
 *   <li>提交后默认 audit_status=0（待审核），前台只能读取 audit_status=1（通过）的留言；</li>
 *   <li>个人中心的查询/删除一律以 token 中的 userId 为准，操作他人数据返回 403；</li>
 *   <li>审核通过/驳回同时记录审核人、审核时间与备注，便于回溯。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    /** 审核状态：待审核 */
    private static final int AUDIT_PENDING = 0;

    /** 审核状态：通过 */
    private static final int AUDIT_APPROVED = 1;

    /** 审核状态：驳回 */
    private static final int AUDIT_REJECTED = 2;

    private final MessageMapper messageMapper;

    private final SysUserMapper sysUserMapper;

    @Override
    public PageResult<MessageVO> pageForPublic(MessageQueryDTO query) {
        Page<Message> page = new Page<>(query.getPageNum(), query.getPageSize());
        // 前台强制只查审核通过，忽略任何审核状态入参
        IPage<Message> result = messageMapper.selectPage(page, buildWrapper(query, AUDIT_APPROVED, null));
        return toPageResult(result);
    }

    @Override
    public MessageVO detailForPublic(Long id) {
        Message entity = messageMapper.selectById(id);
        if (entity == null || !Integer.valueOf(AUDIT_APPROVED).equals(entity.getAuditStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "留言不存在或未通过审核");
        }
        return toVO(entity, loadUserMap(List.of(entity)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submit(MessageSubmitDTO dto) {
        Long userId = currentUserId();

        Message entity = new Message();
        entity.setUserId(userId);
        entity.setContent(dto.getContent().trim());
        // 提交即待审核，审核字段留空等待后台处理
        entity.setAuditStatus(AUDIT_PENDING);
        entity.setIsDeleted(0);
        messageMapper.insert(entity);
        log.info("提交留言 | id={} | userId={} | 操作人={}", entity.getId(), userId,
                SecurityUtils.getCurrentUsername());
        return entity.getId();
    }

    @Override
    public PageResult<MessageVO> pageMine(MessageQueryDTO query) {
        Long userId = currentUserId();
        Page<Message> page = new Page<>(query.getPageNum(), query.getPageSize());
        // 个人中心固定按当前登录用户过滤，前端无法通过参数查看他人留言
        IPage<Message> result = messageMapper.selectPage(page, buildWrapper(query, null, userId));
        return toPageResult(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMine(Long id) {
        Long userId = currentUserId();
        Message existing = getExisting(id);
        checkOwner(existing.getUserId(), userId);
        messageMapper.deleteById(id);
        log.info("用户删除自己的留言 | id={} | userId={}", id, userId);
    }

    @Override
    public PageResult<MessageVO> pageForAdmin(MessageQueryDTO query) {
        Page<Message> page = new Page<>(query.getPageNum(), query.getPageSize());
        IPage<Message> result = messageMapper.selectPage(page, buildWrapper(query, query.getAuditStatus(), null));
        return toPageResult(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, MessageAuditDTO dto) {
        Message existing = getExisting(id);
        validateAuditResult(dto);

        Message entity = new Message();
        entity.setId(id);
        entity.setAuditStatus(dto.getAuditStatus());
        entity.setAuditRemark(dto.getAuditRemark());
        entity.setAuditorId(SecurityUtils.getCurrentUserId());
        entity.setAuditTime(LocalDateTime.now());
        messageMapper.updateById(entity);
        log.info("审核留言 | id={} | {} -> {} | 审核人={}", id, existing.getAuditStatus(), dto.getAuditStatus(),
                SecurityUtils.getCurrentUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getExisting(id);
        messageMapper.deleteById(id);
        log.info("后台逻辑删除留言 | id={} | 操作人={}", id, SecurityUtils.getCurrentUsername());
    }

    /**
     * 构建列表查询条件。
     *
     * @param status 审核状态，null 表示不限（个人中心 / 后台未筛选时）
     * @param userId 用户ID，null 表示不限（前台 / 后台）
     */
    private LambdaQueryWrapper<Message> buildWrapper(MessageQueryDTO query, Integer status, Long userId) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        String keyword = trimToNull(query.getKeyword());
        wrapper.like(keyword != null, Message::getContent, keyword);
        wrapper.eq(status != null, Message::getAuditStatus, status);
        wrapper.eq(userId != null, Message::getUserId, userId);
        // 留言按提交时间倒序，最新的排在最前
        wrapper.orderByDesc(Message::getCreateTime).orderByDesc(Message::getId);
        return wrapper;
    }

    /**
     * 审核参数校验：审核结果只能为通过 / 驳回，驳回时必须填写原因。
     *
     * <p>前端驳回弹窗虽已做必填校验，但接口可被绕过，因此后端必须二次校验。</p>
     *
     * @param dto 审核入参
     */
    private void validateAuditResult(MessageAuditDTO dto) {
        int auditStatus = dto.getAuditStatus();
        if (auditStatus != AUDIT_APPROVED && auditStatus != AUDIT_REJECTED) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "审核结果只能为通过或驳回");
        }
        if (auditStatus == AUDIT_REJECTED && !StringUtils.hasText(dto.getAuditRemark())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "驳回时必须填写原因");
        }
    }

    /**
     * 查询未删除的留言，不存在直接抛业务异常（404）。
     */
    private Message getExisting(Long id) {
        Message existing = messageMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "留言不存在或已删除");
        }
        return existing;
    }

    /**
     * 数据归属校验：非本人数据统一返回 403，防止越权修改他人内容。
     */
    private void checkOwner(Long ownerId, Long currentUserId) {
        if (ownerId == null || !ownerId.equals(currentUserId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作他人留言");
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
     * 批量加载留言用户信息（昵称 / 头像），避免逐条查询。
     */
    private Map<Long, SysUser> loadUserMap(List<Message> records) {
        List<Long> userIds = records.stream().map(Message::getUserId).distinct().toList();
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return sysUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, user -> user, (a, b) -> a));
    }

    /**
     * 实体分页转视图分页，批量回填用户昵称与头像。
     */
    private PageResult<MessageVO> toPageResult(IPage<Message> result) {
        Map<Long, SysUser> userMap = loadUserMap(result.getRecords());
        List<MessageVO> vos = result.getRecords().stream()
                .map(message -> toVO(message, userMap))
                .toList();
        return new PageResult<>(vos, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * 实体转视图对象。
     */
    private MessageVO toVO(Message entity, Map<Long, SysUser> userMap) {
        MessageVO vo = new MessageVO();
        BeanUtils.copyProperties(entity, vo);
        SysUser user = userMap.get(entity.getUserId());
        if (user != null) {
            vo.setNickname(user.getNickname() == null ? user.getUsername() : user.getNickname());
            vo.setAvatar(user.getAvatar());
        }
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
