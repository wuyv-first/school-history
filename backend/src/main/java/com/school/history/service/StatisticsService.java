package com.school.history.service;

import com.school.history.vo.AdminStatisticsVO;

/**
 * 后台数据概览业务接口。
 */
public interface StatisticsService {

    /**
     * 统计后台核心数据（内容量、审核待办与用户数）。
     *
     * @return 统计数据
     */
    AdminStatisticsVO overview();
}
