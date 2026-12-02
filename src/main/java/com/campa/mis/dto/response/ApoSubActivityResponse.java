package com.campa.mis.dto.response;

import java.util.List;

public record ApoSubActivityResponse(
        Long id,
        String subActivityName,
        String unit,
        String justification,
        Integer displayOrder,
        List<ApoTargetResponse> targets
) {}