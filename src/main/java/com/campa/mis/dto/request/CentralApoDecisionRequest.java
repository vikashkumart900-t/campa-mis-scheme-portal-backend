package com.campa.mis.dto.request;

import java.time.LocalDateTime;

public record CentralApoDecisionRequest(
		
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
