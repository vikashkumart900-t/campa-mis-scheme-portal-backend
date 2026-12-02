package com.campa.mis.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record StateHodLoginRequest(

        @NotNull
        Long schemeId,

        @NotBlank
        @Email
        String email,

        @NotBlank
        String password

) {}