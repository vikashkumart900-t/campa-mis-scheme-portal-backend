package com.campa.mis.service;

import com.campa.mis.dto.request.ApoSaveRequest;
import com.campa.mis.dto.request.CentralApoDecisionRequest;
import com.campa.mis.dto.response.ApoGetResponse;
import com.campa.mis.dto.response.ApoSaveResponse;
import com.campa.mis.dto.response.CentralApoListingResponse;

public interface CentralApoService {

	ApoSaveResponse saveCentralApo(Long schemeId, Long organizationId, ApoSaveRequest request);

	ApoGetResponse getCentralApo(Long schemeId, Long organizationId);

	CentralApoListingResponse getCentralApoListing(Long schemeId, Long organizationId);

	CentralApoListingResponse saveCentralApoDecision(Long schemeId, Long organizationId,
			CentralApoDecisionRequest request);

}
