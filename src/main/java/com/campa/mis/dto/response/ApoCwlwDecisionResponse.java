package com.campa.mis.dto.response;

public record ApoCwlwDecisionResponse(
		
		Long id,

        Long schemeId,

        Long officeId,

        String cwlwDecision,

        String cwlwRemarks,

        String pdDecision,

        String pdRemarks,

        String campaDecision,

        String campaRemarks
		
		) {

}
