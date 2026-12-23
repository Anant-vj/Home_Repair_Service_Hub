package edu.sst.homerepairservicehub.dto;

import java.util.List;

public record RepairRequestPageResponse(
        List<RepairRequestResponse> content,
        Integer page,
        Integer size,
        Long totalElements,
        Integer totalPages,
        Boolean first,
        Boolean last
) {
}
