package com.campa.mis.service;

import java.util.List;

import com.campa.mis.dto.request.BulkStateHodEmailRequest;
import com.campa.mis.dto.response.BulkStateHodEmailResponse;
import com.campa.mis.dto.response.StateHodRegistrationResponse;

public interface StateHodAccountService {

	BulkStateHodEmailResponse bulkSendEmail(BulkStateHodEmailRequest request);

	 List<StateHodRegistrationResponse> getStateHodStatus(Long schemeId);

}
