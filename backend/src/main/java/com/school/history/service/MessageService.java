package com.school.history.service;

import com.school.history.common.result.PageResult;
import com.school.history.dto.MessageAuditDTO;
import com.school.history.dto.MessageQueryDTO;
import com.school.history.dto.MessageSubmitDTO;
import com.school.history.vo.MessageVO;

/**
 * 校友留言业务接口。
 *
 * <p>数据流向：用户提交（待审核）→ 内容管理员审核 → 通过后前台公开可见；
 * 用户只能查看与删除自己的留言，后台可查看全部并执行审核。</p>
 */
public interface MessageService {

    /**
     * 前台公开留言分页，仅返回审核通过的留言。
     */
    PageResult<MessageVO> pageForPublic(MessageQueryDTO query);

    /**
     * 前台留言详情，未审核通过时返回 404。
     */
    MessageVO detailForPublic(Long id);

    /**
     * 提交留言，提交人取自当前登录用户，初始状态为待审核。
     *
     * @return 新留言ID
     */
    Long submit(MessageSubmitDTO dto);

    /**
     * 我的留言分页（含审核状态，仅本人数据）。
     */
    PageResult<MessageVO> pageMine(MessageQueryDTO query);

    /**
     * 删除自己的留言（逻辑删除），非本人数据返回 403。
     */
    void deleteMine(Long id);

    /**
     * 后台留言分页，支持审核状态与关键词筛选。
     */
    PageResult<MessageVO> pageForAdmin(MessageQueryDTO query);

    /**
     * 审核留言（通过 / 驳回），记录审核人与审核时间。
     */
    void audit(Long id, MessageAuditDTO dto);

    /**
     * 后台逻辑删除留言。
     */
    void delete(Long id);
}
