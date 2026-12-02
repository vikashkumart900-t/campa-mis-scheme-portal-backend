package com.campa.mis.dto.request;

import java.util.List;

public record ApoActivityRequest(

    
    String activityName,

    Integer displayOrder,

    List<ApoSubActivityRequest> subActivities

) {}