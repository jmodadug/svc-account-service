package com.rideapp.account.model;

import java.util.List;
import java.util.function.Function;

/**
 * One page of a list. page starts at 0.
 * Every paged endpoint takes ?page=0&size=20 and returns this shape.
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    /** Same page, with each row converted. */
    public <R> PageResponse<R> map(Function<T, R> mapper) {
        return new PageResponse<>(content.stream().map(mapper).toList(), page, size, totalElements, totalPages);
    }
}
