package com.era.ums.shared.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * Generic paginated response wrapper.
 * Used whenever a list endpoint supports pagination.
 * Mirrors Spring Data's Page<T> metadata shape so the frontend
 * gets consistent pagination info regardless of the data source.
 */
@Getter
@Builder
public class PagedResponse<T> {

    private List<T> content;

    private int page;           // current page number (0-based)
    private int size;           // page size requested
    private long totalElements; // total records matching the query
    private int totalPages;     // total number of pages
    private boolean last;       // true if this is the last page
}
