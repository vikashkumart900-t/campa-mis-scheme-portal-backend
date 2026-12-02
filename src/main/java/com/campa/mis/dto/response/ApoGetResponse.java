package com.campa.mis.dto.response;

import java.util.List;

public record ApoGetResponse(
        Long schemeId,
        List<ApoYearResponse> years,
        List<ApoComponentResponse> components
) {}