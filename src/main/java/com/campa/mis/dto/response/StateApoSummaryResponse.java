package com.campa.mis.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StateApoSummaryResponse(

        Long schemeId,
        String proposalId,
        String schemeName,
        BigDecimal stateFund,
        LocalDateTime lastUpdatedAt,

        String cwlwStatus,
        String pdStatus,
        String campaStatus,

        Long officeId,
        String officeName,
        String stateCode,
        String stateName

) {}