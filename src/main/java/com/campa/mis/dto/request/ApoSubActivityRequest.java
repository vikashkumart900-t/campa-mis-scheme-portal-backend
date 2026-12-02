package com.campa.mis.dto.request;

import java.util.List;

public record ApoSubActivityRequest(

    
    String subActivityName,

    String unit,

    String justification,

    Integer displayOrder,

    List<ApoTargetRequest> targets

) {}