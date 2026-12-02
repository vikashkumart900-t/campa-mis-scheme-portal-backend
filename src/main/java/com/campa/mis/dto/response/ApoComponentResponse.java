package com.campa.mis.dto.response;

import java.util.List;

public record ApoComponentResponse(
        Long id,
        String componentName,
        String unit,
        String justification,
        Integer displayOrder,
        List<ApoTargetResponse> targets,
        List<ApoActivityResponse> activities
) {}