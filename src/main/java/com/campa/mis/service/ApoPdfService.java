package com.campa.mis.service;

public interface ApoPdfService {

	byte[] generateApoPdf(Long schemeId,Long officeId);
	
	byte[] generateCentralApoPdf(Long schemeId,Long organizationId);
}
