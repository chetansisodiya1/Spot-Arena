package com.papermarket.common;

import java.util.List;
import java.util.Map;

public record Page<T>(List<T> items, int limit, int offset, boolean hasMore) {
    public static <T> Page<T> of(List<T> rows, Pagination pagination) {
        boolean hasMore = rows.size() > pagination.limit();
        List<T> items = hasMore ? rows.subList(0, pagination.limit()) : rows;
        return new Page<>(items, pagination.limit(), pagination.offset(), hasMore);
    }

    public static Pagination parsePagination(Map<String, String> query) {
        return parsePagination(query, 100);
    }

    public static Pagination parsePagination(Map<String, String> query, int max) {
        int limit = 50;
        int offset = 0;
        if (query.containsKey("limit")) {
            try {
                limit = Integer.parseInt(query.get("limit"));
            } catch (NumberFormatException e) {
                throw Errors.validation("limit must be an integer between 1 and " + max);
            }
        }
        if (query.containsKey("offset")) {
            try {
                offset = Integer.parseInt(query.get("offset"));
            } catch (NumberFormatException e) {
                throw Errors.validation("offset must be a non-negative integer");
            }
        }
        if (limit < 1 || limit > max) {
            throw Errors.validation("limit must be an integer between 1 and " + max);
        }
        if (offset < 0) {
            throw Errors.validation("offset must be a non-negative integer");
        }
        return new Pagination(limit, offset);
    }
}
