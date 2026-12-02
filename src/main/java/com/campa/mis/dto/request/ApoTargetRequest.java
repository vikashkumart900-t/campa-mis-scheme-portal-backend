package com.campa.mis.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ApoTargetRequest(

    @NotNull
    @Positive
    Integer yearNumber,

    BigDecimal physicalTarget,

    BigDecimal financialTarget

) {}