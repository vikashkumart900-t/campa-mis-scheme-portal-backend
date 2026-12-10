package com.campa.mis.dto.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PariveshLoginData(

        String jwt,

        String name,

        List<String> roleName,

        String expiryTime,

        String refreshToken,

        Boolean isFirstAttempt,

        String username,

        Integer sessionValidityTime,

        String userType,

        @JsonProperty("stateid")
        Long stateId,

        @JsonProperty("officetype_abbreviation")
        List<String> officeTypeAbbreviation,

        @JsonProperty("roleNameAbbreviationDtos")
        List<PariveshRoleOfficeDto> roleNameAbbreviationDtos,

        @JsonProperty("userid")
        Long userId,

        String stateName

) {}