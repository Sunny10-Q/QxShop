package com.sunny.qxshop.common.api;


import lombok.Getter;

import java.util.List;

/**
 * 分页统一 API 响应体。
 *
 * @author 晴曛
 * @since 2026-07-27
 */
@Getter
public class PageResponse<T> {

    private List<T> items;
    private long page;
    private long pageSize;
    private long total;

    public static <T> PageResponse<T> of(
            List<T> items,
            long page,
            long pageSize,
            long total) {
        PageResponse<T> response = new PageResponse<>();
        response.items = items;
        response.page = page;
        response.pageSize = pageSize;
        response.total = total;
        return response;
    }
}