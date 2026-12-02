package com.campa.mis.dto.response;

public record ApoSaveResponse(
        String message,
        Long schemeId,
        int totalYears,
        int totalComponents,
        int totalActivities,
        int totalSubActivities,
        int totalTargets
) {}