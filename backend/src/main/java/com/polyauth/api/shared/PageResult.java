/* 文件说明：PageResult 负责页面相关职责。 */

package com.polyauth.api.shared;

import lombok.Data;

import java.util.List;

/**
 * 分页响应结果。
 *
 * <p>对应 API 设计说明书 1.3 分页响应 data 结构：
 * <pre>
 * { "total": 10000, "page": 1, "page_size": 20, "list": [] }
 * </pre>
 */
@Data
public class PageResult<T> {

    /** 总记录数 */
    private long total;

    /** 当前页码（从 1 开始） */
    private int page;

    /** 每页大小 */
    private int pageSize;

    /** 数据列表 */
    private List<T> list;

    /**
     * 创建 PageResult 实例并完成对象初始化。
     */
    public PageResult() {
    }

    /**
     * 创建 PageResult 实例并完成对象初始化。
     */
    public PageResult(long total, int page, int pageSize, List<T> list) {
        this.total = total;
        this.page = page;
        this.pageSize = pageSize;
        this.list = list;
    }

    /**
     * 封装 of 对应的辅助计算、转换或状态操作。
     */
    public static <T> PageResult<T> of(long total, int page, int pageSize, List<T> list) {
        return new PageResult<>(total, page, pageSize, list);
    }
}
