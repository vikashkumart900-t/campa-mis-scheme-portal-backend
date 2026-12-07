package com.campa.mis.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ApoCwlwDecisionRequest(
		
		@NotNull
        Long officeId,

        @NotBlank
        String decision,

        @NotBlank
        String remarks,
        
        @NotNull
        Long schemeId,
        
        String stateCode
		
		) {

}
