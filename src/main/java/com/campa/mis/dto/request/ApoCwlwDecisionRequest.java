package com.campa.mis.dto.request;

import jakarta.validation.constraints.NotNull;

public record ApoCwlwDecisionRequest(
		
        Long officeId,
        
        @NotNull
        Long schemeId,
        
        String stateCode,
        
        String role,
        
        String cwlwDecision,
        String cwlwRemarks,

        String pdDecision,
        String pdRemarks,
        
        String campaDecision,
        String campaRemarks
		
		) {

}
