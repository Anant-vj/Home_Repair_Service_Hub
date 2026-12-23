package edu.sst.homerepairservicehub.dto;

import java.util.List;

public record CustomerProfilePageResponse(
        List<CustomerProfileResponse> content,
        Integer page,
        Integer size,
        Long totalElements,
        Integer totalPages,
        Boolean first,
        Boolean last
) {
}
