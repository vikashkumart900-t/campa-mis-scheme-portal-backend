package com.campa.mis.dto.response;

import java.util.List;

public record ApoActivityResponse(
        Long id,
        String activityName,
        Integer displayOrder,
        List<ApoSubActivityResponse> subActivities
) {}