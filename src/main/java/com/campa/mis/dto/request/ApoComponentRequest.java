package com.campa.mis.dto.request;

import java.util.List;

public record ApoComponentRequest(

    
    String componentName,

    String unit,

    String justification,

    Integer displayOrder,

    List<ApoTargetRequest> targets,

    List<ApoActivityRequest> activities

) {}