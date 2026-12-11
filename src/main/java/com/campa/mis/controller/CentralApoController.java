package com.campa.mis.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.campa.mis.dto.request.ApoSaveRequest;
import com.campa.mis.dto.request.CentralApoDecisionRequest;
import com.campa.mis.dto.response.ApoGetResponse;
import com.campa.mis.dto.response.ApoSaveResponse;
import com.campa.mis.dto.response.CentralApoListingResponse;
import com.campa.mis.service.ApoPdfService;
import com.campa.mis.service.CentralApoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/mis")
@RequiredArgsConstructor
public class CentralApoController {

	private final CentralApoService centralApoService;

	private final ApoPdfService apoPdfService;

	// CREATE / UPDATE CENTRAL APO
	@PostMapping("/central-apo/{schemeId}/{organizationId}")
	public ResponseEntity<ApoSaveResponse> saveCentralApo(@PathVariable Long schemeId,
			@PathVariable Long organizationId, @Valid @RequestBody ApoSaveRequest request) {

		ApoSaveResponse response = centralApoService.saveCentralApo(schemeId, organizationId, request);

		return ResponseEntity.ok(response);
	}

	// GET COMPLETE CENTRAL APO BY SCHEME ID
	@GetMapping("/fetch-central-apo/{schemeId}/{organizationId}")
	public ResponseEntity<ApoGetResponse> getCentralApo(@PathVariable Long schemeId,
			@PathVariable Long organizationId) {

		ApoGetResponse response = centralApoService.getCentralApo(schemeId, organizationId);

		return ResponseEntity.ok(response);
	}

	// DOWNLOAD CENTRAL APO PDF
	@GetMapping("/central-apo-pdf/{schemeId}/{organizationId}")
	public ResponseEntity<byte[]> downloadCentralApoPdf(@PathVariable Long schemeId,
			@PathVariable Long organizationId) {

		byte[] pdf = apoPdfService.generateCentralApoPdf(schemeId, organizationId);

		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=Central_APO_" + schemeId + ".pdf")
				.contentType(MediaType.APPLICATION_PDF).body(pdf);
	}

	@GetMapping("/fetch-central-apo-listing/{schemeId}/{organizationId}")
	public ResponseEntity<CentralApoListingResponse> getCentralApoListing(@PathVariable Long schemeId,
			@PathVariable Long organizationId) {

		return ResponseEntity.ok(centralApoService.getCentralApoListing(schemeId, organizationId));
	}

	@PostMapping("/central-apo/decision/{schemeId}/{organizationId}")
	public ResponseEntity<CentralApoListingResponse> submitCentralApo(@PathVariable Long schemeId,
			@PathVariable Long organizationId, @RequestBody CentralApoDecisionRequest apoDecisionRequest) {

		System.out.println("Request: " + apoDecisionRequest);
		System.out.println("HOD Decision: " + apoDecisionRequest.hodDecision());

		CentralApoListingResponse response = centralApoService.saveCentralApoDecision(schemeId, organizationId,
				apoDecisionRequest);

		return ResponseEntity.ok(response);
	}

}