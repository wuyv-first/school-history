package com.school.history.service;

import com.school.history.common.result.PageResult;
import com.school.history.dto.ContributionAuditDTO;
import com.school.history.dto.ContributionQueryDTO;
import com.school.history.dto.ContributionSubmitDTO;
import com.school.history.vo.ContributionVO;

/**
 * 校史投稿业务接口。
 *
 * <p>数据流向：用户提交（待审核）→ 内容管理员审核（可转为文章草稿）→ 通过后前台可见；
 * 用户只能查看与删除自己的投稿，后台可查看全部并执行审核。</p>
 */
public interface ContributionService {

    /**
     * 前台公开投稿分页，仅返回审核通过的投稿（不含联系方式）。
     */
    PageResult<ContributionVO> pageForPublic(ContributionQueryDTO query);

    /**
     * 前台投稿详情，未审核通过时返回 404（不含联系方式）。
     */
    ContributionVO detailForPublic(Long id);

    /**
     * 提交投稿，投稿人取自当前登录用户，初始状态为待审核。
     *
     * @return 新投稿ID
     */
    Long submit(ContributionSubmitDTO dto);

    /**
     * 我的投稿分页（含审核状态与审核备注，仅本人数据）。
     */
    PageResult<ContributionVO> pageMine(ContributionQueryDTO query);

    /**
     * 删除自己的投稿（逻辑删除），仅未通过审核的投稿可删除；非本人数据返回 403。
     */
    void deleteMine(Long id);

    /**
     * 后台投稿分页，支持审核状态与关键词筛选。
     */
    PageResult<ContributionVO> pageForAdmin(ContributionQueryDTO query);

    /**
     * 审核投稿（通过 / 驳回），通过时可选转为文章草稿。
     */
    void audit(Long id, ContributionAuditDTO dto);

    /**
     * 后台逻辑删除投稿。
     */
    void delete(Long id);
}
