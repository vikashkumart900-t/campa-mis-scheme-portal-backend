package com.campa.mis.service;

import com.campa.mis.dto.request.ApoSaveRequest;
import com.campa.mis.dto.response.ApoGetResponse;
import com.campa.mis.dto.response.ApoSaveResponse;
import com.campa.mis.dto.response.StateApoSummaryResponse;

public interface ApoService {

	ApoSaveResponse saveApo(Long schemeId, ApoSaveRequest request);

	ApoGetResponse getApo(Long schemeId);

	StateApoSummaryResponse getDfoApoListing(Long schemeId);

	StateApoSummaryResponse getCwlwApoListing(Long schemeId);

}