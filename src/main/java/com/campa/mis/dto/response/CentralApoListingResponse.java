package com.campa.mis.dto.response;

import java.time.LocalDateTime;

public record CentralApoListingResponse(

		Long schemeId,
        String schemeName,
        String iaDecision,
        String hodDecision,
        String pdDecision,
        String campaDecision,
        String hodRemarks,
        String pdRemarks,
        String campaRemarks,
        LocalDateTime lastUpdatedAt
		
) {
}
