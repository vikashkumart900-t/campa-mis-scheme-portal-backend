package com.campa.mis.service;

import com.campa.mis.dto.request.ApoSaveRequest;
import com.campa.mis.dto.response.ApoGetResponse;
import com.campa.mis.dto.response.ApoSaveResponse;

public interface ApoService {

	ApoSaveResponse saveApo(Long schemeId, ApoSaveRequest request);

	void deleteApo(Long schemeId);

	ApoGetResponse getApo(Long schemeId);
}