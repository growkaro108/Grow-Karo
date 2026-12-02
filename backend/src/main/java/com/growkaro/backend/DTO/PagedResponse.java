package com.growkaro.backend.DTO;

import java.util.List;

import org.springframework.data.domain.Page;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class PagedResponse<T> {
    private List<T> content;
    private long totalElements;
    private int totalPages;
    private int offset; // index of the first item on this page (0-based)
    private int limit; // page size requested
    private boolean hasNext;
    private boolean hasPrevious;

    public static <T> PagedResponse<T> from(Page<T> page, int offset, int limit) {
        return PagedResponse.<T>builder()
                .content(page.getContent())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .offset(offset)
                .limit(limit)
                .hasNext(page.hasNext())
                .hasPrevious(page.hasPrevious())
                .build();
    }
    

    // from list of entity to page response
    public static <T> PagedResponse<T> from(List<T> content, int offset, int limit) {
        return PagedResponse.<T>builder()
                .content(content)
                .totalElements(content.size())
                .totalPages((int) Math.ceil((double) content.size() / limit))
                .offset(offset)
                .limit(limit)
                .hasNext(false)
                .hasPrevious(false)
                .build();
    }

    public static <T> PagedResponse<T> from(List<T> content, int offset, int limit,long totalElements) {
        return PagedResponse.<T>builder()
                .content(content)
                .totalElements(totalElements)
                .totalPages((int) Math.ceil((double) totalElements / limit))
                .offset(offset)
                .limit(limit)
                .hasNext(false)
                .hasPrevious(false)
                .build();
    }
}
