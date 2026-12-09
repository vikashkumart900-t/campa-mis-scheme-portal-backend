package com.campa.mis.dto.request;

import java.util.List;

import jakarta.validation.Valid;

public record ApoSaveRequest(

    Long officeId,
    
    String stateName,
		
    List<@Valid ApoYearRequest> years,

    
    List<@Valid ApoComponentRequest> components

) {}