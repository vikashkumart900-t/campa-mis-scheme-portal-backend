package com.campa.mis.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ApoYearRequest(

    @NotNull
    @Positive
    Integer yearNumber,

    String yearLabel

) {}