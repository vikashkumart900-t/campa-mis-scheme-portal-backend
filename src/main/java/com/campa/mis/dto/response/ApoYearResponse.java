package com.campa.mis.dto.response;

public record ApoYearResponse(
        Long id,
        Integer yearNumber,
        String yearLabel
) {}