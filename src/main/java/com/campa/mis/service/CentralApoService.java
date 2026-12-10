package com.campa.mis.service;

import com.campa.mis.dto.request.ApoSaveRequest;
import com.campa.mis.dto.response.ApoGetResponse;
import com.campa.mis.dto.response.ApoSaveResponse;

public interface CentralApoService {

	ApoSaveResponse saveCentralApo(Long schemeId, Long organizationId, ApoSaveRequest request);

	ApoGetResponse getCentralApo(Long schemeId,Long organizationId);

}
