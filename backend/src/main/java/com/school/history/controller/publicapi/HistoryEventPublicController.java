package com.school.history.controller.publicapi;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.HistoryEventQueryDTO;
import com.school.history.service.HistoryEventService;
import com.school.history.vo.HistoryEventVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 校史大事记 · 前台公开接口（无需登录）。
 *
 * <p>只暴露展示中的事件（status=1），隐藏与已删除数据对前台不可见。</p>
 */
@Tag(name = "11-校史大事记(前台)", description = "时间轴事件列表与详情，无需登录")
@RestController
@RequestMapping("/api/public/history-events")
@RequiredArgsConstructor
@Validated
public class HistoryEventPublicController {

    private final HistoryEventService historyEventService;

    /**
     * 大事记分页列表。
     *
     * @param query 关键词、年份、分页参数
     * @return 分页结果，按年份月份倒序
     */
    @Operation(summary = "大事记分页列表", description = "仅返回展示中的事件，支持关键词与年份筛选，按年份月份倒序")
    @GetMapping
    public Result<PageResult<HistoryEventVO>> page(@Valid HistoryEventQueryDTO query) {
        return Result.ok(historyEventService.pageForPublic(query));
    }

    /**
     * 大事记详情。
     *
     * @param id 事件ID
     * @return 事件详情
     */
    @Operation(summary = "大事记详情", description = "仅返回展示中的事件，其他状态返回 404")
    @GetMapping("/{id}")
    public Result<HistoryEventVO> detail(
            @Parameter(description = "事件ID", required = true, example = "1")
            @PathVariable @Positive(message = "事件ID必须为正整数") Long id) {
        return Result.ok(historyEventService.detailForPublic(id));
    }
}
