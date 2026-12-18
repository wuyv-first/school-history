package com.school.history.controller.admin;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.HistoryEventQueryDTO;
import com.school.history.dto.HistoryEventSaveDTO;
import com.school.history.dto.StatusDTO;
import com.school.history.service.HistoryEventService;
import com.school.history.vo.HistoryEventVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 校史大事记 · 后台管理接口。
 *
 * <p>权限：内容管理员（CONTENT_ADMIN）及以上角色可访问。</p>
 */
@Tag(name = "24-大事记管理(后台)", description = "大事记新增、编辑、逻辑删除、分页查询与状态切换")
@RestController
@RequestMapping("/api/admin/history-events")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CONTENT_ADMIN')")
public class HistoryEventAdminController {

    private final HistoryEventService historyEventService;

    /**
     * 后台大事记分页列表。
     *
     * @param query 关键词、年份、状态、分页参数
     * @return 分页结果（含隐藏数据）
     */
    @Operation(summary = "大事记分页列表", description = "可按状态（展示/隐藏）与年份筛选，返回全部未删除事件")
    @GetMapping
    public Result<PageResult<HistoryEventVO>> page(@Valid HistoryEventQueryDTO query) {
        return Result.ok(historyEventService.pageForAdmin(query));
    }

    /**
     * 新增大事记。
     *
     * @param dto 事件内容
     * @return 新事件ID
     */
    @Operation(summary = "新增大事记", description = "年份、标题、状态必填")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody HistoryEventSaveDTO dto) {
        return Result.ok("新增成功", historyEventService.create(dto));
    }

    /**
     * 编辑大事记。
     *
     * @param id  事件ID
     * @param dto 事件内容
     * @return 操作结果
     */
    @Operation(summary = "编辑大事记", description = "按ID全量更新，事件不存在时返回 404")
    @PutMapping("/{id}")
    public Result<Void> update(
            @Parameter(description = "事件ID", required = true, example = "1")
            @PathVariable @Positive(message = "事件ID必须为正整数") Long id,
            @Valid @RequestBody HistoryEventSaveDTO dto) {
        historyEventService.update(id, dto);
        return Result.ok("修改成功", null);
    }

    /**
     * 逻辑删除大事记。
     *
     * @param id 事件ID
     * @return 操作结果
     */
    @Operation(summary = "删除大事记", description = "逻辑删除（is_deleted 置 1），数据不做物理清除")
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @Parameter(description = "事件ID", required = true, example = "1")
            @PathVariable @Positive(message = "事件ID必须为正整数") Long id) {
        historyEventService.delete(id);
        return Result.ok("删除成功", null);
    }

    /**
     * 状态切换（展示 ⇄ 隐藏）。
     *
     * @param id  事件ID
     * @param dto 目标状态
     * @return 操作结果
     */
    @Operation(summary = "大事记状态切换", description = "在展示(1)与隐藏(0)之间切换，隐藏后前台不可见")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(
            @Parameter(description = "事件ID", required = true, example = "1")
            @PathVariable @Positive(message = "事件ID必须为正整数") Long id,
            @Valid @RequestBody StatusDTO dto) {
        historyEventService.updateStatus(id, dto.getStatus());
        return Result.ok("状态更新成功", null);
    }
}
