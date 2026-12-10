package com.campa.mis.controller;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.campa.mis.dto.request.ApoCwlwDecisionRequest;
import com.campa.mis.dto.request.ApoSaveRequest;
import com.campa.mis.dto.response.ApoCwlwDecisionResponse;
import com.campa.mis.dto.response.ApoGetResponse;
import com.campa.mis.dto.response.ApoSaveResponse;
import com.campa.mis.dto.response.DfoApoSummaryResponse;
import com.campa.mis.dto.response.NominatedStateResponse;
import com.campa.mis.dto.response.StateApoSummaryResponse;
import com.campa.mis.service.ApoPdfService;
import com.campa.mis.service.ApoService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/mis")
@RequiredArgsConstructor
public class StateApoController {

	private final ApoService apoService;
	private final ApoPdfService apoPdfService;

	// CREATE / UPDATE APO
	@PostMapping("/state-apo/{schemeId}")
	public ResponseEntity<ApoSaveResponse> saveStatedApo(@PathVariable Long schemeId,
			@Valid @RequestBody ApoSaveRequest request) {

		ApoSaveResponse response = this.apoService.saveStatedApo(schemeId, request);

		return ResponseEntity.ok(response);
	}

	// GET COMPLETE APO BY SCHEME ID
	@GetMapping("/fetch-state-apo/{schemeId}/{officeId}")
	public ResponseEntity<ApoGetResponse> getStateApo(@PathVariable Long schemeId, @PathVariable Long officeId) {

		ApoGetResponse response = this.apoService.getStateApo(schemeId, officeId);

		return ResponseEntity.ok(response);
	}

	@GetMapping("/fetch-dfo-apo-listing/{schemeId}")
	public ResponseEntity<DfoApoSummaryResponse> getDfoApoListing(@PathVariable Long schemeId) {

		DfoApoSummaryResponse response = this.apoService.getDfoApoListing(schemeId);

		return ResponseEntity.ok(response);
	}

	@GetMapping("/fetch-cwlw-listing/{schemeId}")
	public ResponseEntity<List<StateApoSummaryResponse>> getCwlwApoListingStatus(@PathVariable Long schemeId) {

		List<StateApoSummaryResponse> response = this.apoService.getCwlwApoListingStatus(schemeId);

		return ResponseEntity.ok(response);
	}

	@GetMapping("/fetch-pd-campa-listing/{schemeId}")
	public ResponseEntity<List<StateApoSummaryResponse>> getPdCampaListingStatus(@PathVariable Long schemeId) {

		List<StateApoSummaryResponse> response = apoService.getPdCampaListingStatus(schemeId);

		return ResponseEntity.ok(response);
	}

	@GetMapping("/apo-pdf/{schemeId}/{officeId}")
	public ResponseEntity<byte[]> downloadApoPdf(@PathVariable Long schemeId, @PathVariable Long officeId) {

		byte[] pdf = this.apoPdfService.generateApoPdf(schemeId,officeId);

		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=APO_" + schemeId + ".pdf")
				.contentType(MediaType.APPLICATION_PDF).body(pdf);
	}

	@PostMapping("/state/apo/decision")
	public ResponseEntity<List<ApoCwlwDecisionResponse>> saveStateApoDecision(
			@Valid @RequestBody List<@Valid ApoCwlwDecisionRequest> requests) {

		return ResponseEntity.ok(apoService.saveStateApoDecision(requests));
	}

	@GetMapping("/fetch-nominated-states/{schemeId}")
	public ResponseEntity<List<NominatedStateResponse>> getNominatedStates(@PathVariable Long schemeId) {

		return ResponseEntity.ok(apoService.getNominatedStates(schemeId));
	}

}