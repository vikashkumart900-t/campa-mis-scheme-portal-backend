package com.campa.mis.service;

import java.util.List;

import com.campa.mis.dto.request.ApoCwlwDecisionRequest;
import com.campa.mis.dto.request.ApoSaveRequest;
import com.campa.mis.dto.response.ApoCwlwDecisionResponse;
import com.campa.mis.dto.response.ApoGetResponse;
import com.campa.mis.dto.response.ApoSaveResponse;
import com.campa.mis.dto.response.StateApoSummaryResponse;

import jakarta.validation.Valid;

public interface ApoService {

	ApoSaveResponse saveApo(Long schemeId, ApoSaveRequest request);

	ApoGetResponse getApo(Long schemeId);

	StateApoSummaryResponse getDfoApoListing(Long schemeId);

	List<StateApoSummaryResponse> getCwlwApoListing(Long schemeId);

	List<ApoCwlwDecisionResponse> saveCwlwDecision(List<@Valid ApoCwlwDecisionRequest> requests);

}