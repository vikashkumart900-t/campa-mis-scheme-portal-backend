package com.campa.mis.dto.response;

public record StateHodLoginResponse(
        String accessToken,
        String tokenType,
        Long userId,
        Long schemeId,
        String stateCode,
        String expiresAt,
        String name,
        String email,
        String roleCode,
        String message
) {}
