package com.campa.mis.dto.response;

import java.math.BigDecimal;

public record ApoTargetResponse(
        Integer yearNumber,
        BigDecimal physicalTarget,
        BigDecimal financialTarget
) {}