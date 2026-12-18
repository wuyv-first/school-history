package com.school.history.common.result;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 统一分页返回结构，作为 {@link Result#getData()} 的载荷。
 *
 * <p>分页入参统一为 pageNum / pageSize，出参统一为 records / total / pageNum / pageSize。</p>
 *
 * @param <T> 列表元素类型
 */
@Data
@Schema(description = "分页返回结构")
public class PageResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "当前页数据集合")
    private List<T> records;

    @Schema(description = "总记录数", example = "128")
    private Long total;

    @Schema(description = "当前页码", example = "1")
    private Long pageNum;

    @Schema(description = "每页条数", example = "10")
    private Long pageSize;

    public PageResult() {
        this.records = Collections.emptyList();
        this.total = 0L;
        this.pageNum = 1L;
        this.pageSize = 10L;
    }

    public PageResult(List<T> records, Long total, Long pageNum, Long pageSize) {
        this.records = records == null ? Collections.emptyList() : records;
        this.total = total == null ? 0L : total;
        this.pageNum = pageNum == null ? 1L : pageNum;
        this.pageSize = pageSize == null ? 10L : pageSize;
    }

    /**
     * 由 MyBatis-Plus 的 IPage 对象转换而来，避免各 Service 重复拼装分页结构。
     */
    public static <T> PageResult<T> of(IPage<T> page) {
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 空分页结果，用于无数据场景。
     */
    public static <T> PageResult<T> empty() {
        return new PageResult<>();
    }
}
