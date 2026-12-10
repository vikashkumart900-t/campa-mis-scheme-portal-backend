package com.campa.mis.service;

import java.util.List;

import com.campa.mis.dto.request.ApoCwlwDecisionRequest;
import com.campa.mis.dto.request.ApoSaveRequest;
import com.campa.mis.dto.response.ApoCwlwDecisionResponse;
import com.campa.mis.dto.response.ApoGetResponse;
import com.campa.mis.dto.response.ApoSaveResponse;
import com.campa.mis.dto.response.DfoApoSummaryResponse;
import com.campa.mis.dto.response.NominatedStateResponse;
import com.campa.mis.dto.response.StateApoSummaryResponse;

import jakarta.validation.Valid;

public interface ApoService {

	ApoSaveResponse saveStatedApo(Long schemeId, ApoSaveRequest request);

	ApoGetResponse getStateApo(Long schemeId, Long officeId);

	DfoApoSummaryResponse getDfoApoListing(Long schemeId);

	List<StateApoSummaryResponse> getCwlwApoListingStatus(Long schemeId);

	List<StateApoSummaryResponse> getPdCampaListingStatus(Long schemeId);

	List<ApoCwlwDecisionResponse> saveStateApoDecision(List<@Valid ApoCwlwDecisionRequest> requests);

	List<NominatedStateResponse> getNominatedStates(Long schemeId);

}