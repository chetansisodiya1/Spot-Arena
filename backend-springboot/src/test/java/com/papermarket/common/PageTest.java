package com.papermarket.common;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageTest {
    @Test
    void parsesDefaults() {
        assertEquals(new Pagination(50, 0), Page.parsePagination(Map.of()));
    }

    @Test
    void parsesExplicitValues() {
        assertEquals(new Pagination(20, 40), Page.parsePagination(Map.of("limit", "20", "offset", "40")));
        assertEquals(new Pagination(10, 0), Page.parsePagination(Map.of("limit", "10"), 10));
    }

    @Test
    void rejectsInvalidValues() {
        assertThrows(AppError.class, () -> Page.parsePagination(Map.of("limit", "0")));
        assertThrows(AppError.class, () -> Page.parsePagination(Map.of("limit", "999")));
        assertThrows(AppError.class, () -> Page.parsePagination(Map.of("offset", "-1")));
        assertThrows(AppError.class, () -> Page.parsePagination(Map.of("limit", "nope")));
    }

    @Test
    void detectsFurtherPageFromExtraRow() {
        Page<Integer> page = Page.of(List.of(1, 2, 3), new Pagination(2, 0));
        assertEquals(List.of(1, 2), page.items());
        assertEquals(2, page.limit());
        assertEquals(0, page.offset());
        assertTrue(page.hasMore());
    }
}
