package com.campa.mis.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.campa.mis.dto.request.ApoSaveRequest;
import com.campa.mis.dto.response.ApoGetResponse;
import com.campa.mis.dto.response.ApoSaveResponse;
import com.campa.mis.service.ApoService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/mis")
@RequiredArgsConstructor
public class ApoController {

	private final ApoService apoService;

	// CREATE / UPDATE APO
	@PostMapping("/state-apo/{schemeId}")
	public ResponseEntity<ApoSaveResponse> saveApo(@PathVariable Long schemeId,
			@Valid @RequestBody ApoSaveRequest request) {

		ApoSaveResponse response = this.apoService.saveApo(schemeId, request);

		return ResponseEntity.ok(response);
	}

	// GET COMPLETE APO BY SCHEME ID
	@GetMapping("/state-apo/{schemeId}")
	public ResponseEntity<ApoGetResponse> getApo(@PathVariable Long schemeId) {

		ApoGetResponse response = this.apoService.getApo(schemeId);

		return ResponseEntity.ok(response);
	}

	// DELETE APO
	@DeleteMapping("/state-apo/{schemeId}")
	public ResponseEntity<String> deleteApo(@PathVariable Long schemeId) {

		this.apoService.deleteApo(schemeId);

		return ResponseEntity.ok("APO deleted successfully.");
	}
}