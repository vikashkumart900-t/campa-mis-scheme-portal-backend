
package com.campa.mis.serviceImpl;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import com.campa.mis.dto.request.EcDecisionRequest;
import com.campa.mis.dto.request.EcGbDecisionRequest;
import com.campa.mis.dto.request.GbDecisionRequest;
import com.campa.mis.dto.request.GbStateDecisionRequest;
import com.campa.mis.dto.response.EcDecisionResponse;
import com.campa.mis.dto.response.EcGbDecisionResponse;
import com.campa.mis.dto.response.GbDecisionResponse;
import com.campa.mis.dto.response.GbStateDecisionResponse;
import com.campa.mis.entity.EcDecisionEntity;
import com.campa.mis.entity.GbDecisionEntity;
import com.campa.mis.entity.GbStateDecisionEntity;
import com.campa.mis.entity.SchemeEntity;
import com.campa.mis.entity.SchemeRoleStatusEntity;
import com.campa.mis.entity.StateEntity;
import com.campa.mis.repo.EcDecisionRepository;
import com.campa.mis.repo.GbDecisionRepository;
import com.campa.mis.repo.GbStateDecisionRepository;
import com.campa.mis.repo.SchemeRepository;
import com.campa.mis.repo.SchemeRoleStatusRepository;
import com.campa.mis.repo.StateRepository;
import com.campa.mis.service.EcGbDecisionService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EcGbDecisionServiceImpl implements EcGbDecisionService {

	private final EcDecisionRepository ecRepository;
	private final GbDecisionRepository gbRepository;
	private final GbStateDecisionRepository gbStateRepository;
	private final StateRepository stateRepository;
	private final SchemeRoleStatusRepository schemeRoleStatusRepository;
	private final SchemeRepository schemeRepository;

	// SAVE EC + GB DECISION
	@Override
	@Transactional
	public EcGbDecisionResponse saveEcGbDecision(Long schemeId, EcGbDecisionRequest request,
			MultipartFile ecMinutesFile, MultipartFile gbMinutesFile) {

		// STEP 1: Save EC decision (INSERT OR UPDATE)

		EcDecisionResponse ecResponse = saveEcDecision(schemeId, request.ecDecision(), ecMinutesFile);

		// STEP 2: If EC RETURNED, do not save GB

		if ("RETURNED".equalsIgnoreCase(request.ecDecision().ecDecision())) {

			return new EcGbDecisionResponse(
					"EC decision saved successfully. Proposal returned by EC. GB data was not saved.", ecResponse, null,
					false);
		}

		// STEP 3: EC must be APPROVED before GB

		if (!"APPROVED".equalsIgnoreCase(request.ecDecision().ecDecision())) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"GB decision can only be saved when EC decision is APPROVED");
		}

		// STEP 4: GB request mandatory

		if (request.gbDecision() == null) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"GB decision details are required when EC decision is APPROVED");
		}

		// STEP 5: Save GB decision (INSERT OR UPDATE)

		GbDecisionResponse gbResponse = saveGbDecision(schemeId, request.gbDecision(), gbMinutesFile);

		return new EcGbDecisionResponse("EC and GB decisions saved successfully.", ecResponse, gbResponse, true);
	}

	// SAVE / UPDATE EC DECISION
	@Transactional
	public EcDecisionResponse saveEcDecision(Long schemeId, EcDecisionRequest request, MultipartFile minutesFile) {

		// Find existing EC record using schemeId

		EcDecisionEntity entity = ecRepository.findBySchemeId(schemeId).orElseGet(EcDecisionEntity::new);

		// Insert or update

		entity.setSchemeId(schemeId);
		entity.setMeetingDate(request.meetingDate());
		entity.setAgendaItemNo(request.agendaItemNo());
		entity.setAgendaSubject(request.agendaSubject());
		entity.setEcDecision(request.ecDecision());
		entity.setEcRemarks(request.ecRemarks());

		// Update file only when new file is uploaded

		if (minutesFile != null && !minutesFile.isEmpty()) {

			validatePdf(minutesFile);

			try {
				entity.setMeetingMinutesFileName(minutesFile.getOriginalFilename());

				entity.setMeetingMinutesFileData(minutesFile.getBytes());

			} catch (IOException e) {

				throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
						"Unable to read EC meeting minutes file");
			}
		}

		EcDecisionEntity saved = ecRepository.save(entity);

		return mapEcResponse(saved);
	}

	// SAVE / UPDATE GB DECISION
	@Transactional
	public GbDecisionResponse saveGbDecision(Long schemeId, GbDecisionRequest request, MultipartFile minutesFile) {

		// STEP 1: Check EC decision

		EcDecisionEntity ec = ecRepository.findBySchemeId(schemeId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"EC decision must be entered before GB decision"));

		if (!"APPROVED".equalsIgnoreCase(ec.getEcDecision())) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"GB decision cannot be entered because EC decision is not approved");
		}

		// STEP 2: Find existing GB decision using schemeId

		GbDecisionEntity gbEntity = gbRepository.findBySchemeId(schemeId).orElseGet(GbDecisionEntity::new);

		// STEP 3: Set GB details

		gbEntity.setSchemeId(schemeId);
		gbEntity.setMeetingDate(request.meetingDate());
		gbEntity.setAgendaItemNo(request.agendaItemNo());
		gbEntity.setAgendaSubject(request.agendaSubject());
		gbEntity.setGbDecision(request.gbDecision());
		gbEntity.setGbRemarks(request.gbRemarks());

		gbEntity.setStateFund(request.stateApprovedAmount());
		gbEntity.setCentralFund(request.centralApprovedAmount());

		// STEP 4: Update minutes file only when uploaded

		if (minutesFile != null && !minutesFile.isEmpty()) {

			validatePdf(minutesFile);

			try {
				gbEntity.setMeetingMinutesFileName(minutesFile.getOriginalFilename());

				gbEntity.setMeetingMinutesFileData(minutesFile.getBytes());

			} catch (IOException e) {

				throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
						"Unable to read GB meeting minutes file");
			}
		}

		// STEP 5: Save GB parent record

		// Existing schemeId = UPDATE
		// New schemeId = INSERT

		GbDecisionEntity saved = gbRepository.save(gbEntity);

		// STEP 6: Validate state decisions

		List<GbStateDecisionRequest> stateRequests = request.stateDecisions();

		if (stateRequests == null) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "State decisions cannot be null");
		}

		// STEP 7: Prevent duplicate state codes

		Set<String> stateCodes = new HashSet<>();

		for (GbStateDecisionRequest stateRequest : stateRequests) {

			if (stateRequest.stateCode() == null || stateRequest.stateCode().isBlank()) {

				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "State code cannot be blank");
			}

			if (!stateCodes.add(stateRequest.stateCode())) {

				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"Duplicate state code found: " + stateRequest.stateCode());
			}
		}

		// STEP 8: Delete old state decisions

		gbStateRepository.deleteByGbDecisionId(saved.getGbDecisionId());

		// IMPORTANT:
		// Execute DELETE before INSERT

		gbStateRepository.flush();

		// STEP 9: Prepare latest state decisions

		List<GbStateDecisionEntity> stateEntities = stateRequests.stream()
				.map(stateRequest -> mapStateEntity(saved.getGbDecisionId(), stateRequest)).toList();

		// STEP 10: Insert latest state decisions

		List<GbStateDecisionEntity> savedStates = gbStateRepository.saveAllAndFlush(stateEntities);

		return mapGbResponse(saved, savedStates, null, null, null);
	}

	// STATE DECISION MAPPER
	private GbStateDecisionEntity mapStateEntity(Long gbDecisionId, GbStateDecisionRequest request) {

		GbStateDecisionEntity entity = new GbStateDecisionEntity();

		entity.setGbDecisionId(gbDecisionId);

		entity.setStateCode(request.stateCode());

		entity.setIsSelectedForStateApo(request.isSelectedForStateApo());

		entity.setStateGbDecision(Boolean.TRUE.equals(request.isSelectedForStateApo()) ? "APPROVED" : "NOT_APPROVED");

		return entity;
	}

	// =====================================================
	// EC RESPONSE MAPPER
	// =====================================================

	private EcDecisionResponse mapEcResponse(EcDecisionEntity entity) {

		return new EcDecisionResponse(entity.getEcDecisionId(), entity.getSchemeId(), entity.getMeetingDate(),
				entity.getAgendaItemNo(), entity.getAgendaSubject(), entity.getEcDecision(), entity.getEcRemarks(),
				entity.getMeetingMinutesFileName());
	}

	// =====================================================
	// GB RESPONSE MAPPER
	// =====================================================

	private GbDecisionResponse mapGbResponse(GbDecisionEntity entity, List<GbStateDecisionEntity> states,
			LocalDateTime campaApprovalDate, String schemeName, String proposalID) {

		List<GbStateDecisionResponse> stateResponses = states.stream().map(state -> {

			String stateName = stateRepository.findByStateCode(state.getStateCode()).map(StateEntity::getStateName)
					.orElse(null);

			return new GbStateDecisionResponse(state.getGbStateDecisionId(), state.getStateCode(), stateName,
					state.getIsSelectedForStateApo(), state.getStateGbDecision());
		}).toList();

		return new GbDecisionResponse(entity.getGbDecisionId(), entity.getSchemeId(), entity.getMeetingDate(),
				entity.getAgendaItemNo(), entity.getAgendaSubject(), entity.getGbDecision(), entity.getGbRemarks(),
				entity.getMeetingMinutesFileName(), stateResponses, campaApprovalDate, schemeName, proposalID,
				entity.getStateFund(), entity.getCentralFund());
	}

	// =====================================================
	// PDF VALIDATION
	// =====================================================

	private void validatePdf(MultipartFile file) {

		String contentType = file.getContentType();

		if (contentType == null || !contentType.equalsIgnoreCase("application/pdf")) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PDF files are allowed");
		}

		if (file.getSize() > 40L * 1024 * 1024) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File size must not exceed 40 MB");
		}
	}

	// ---------------- EC FETCH ----------------
	@Override
	@Transactional(readOnly = true)
	public EcDecisionResponse getEcDecision(Long schemeId) {

		EcDecisionEntity entity = ecRepository.findBySchemeId(schemeId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"EC decision not found for scheme ID: " + schemeId));

		return mapEcResponse(entity);
	}

	// ---------------- EC FILE DOWNLOAD ----------------
	@Override
	@Transactional(readOnly = true)
	public byte[] downloadEcMinutes(Long schemeId) {

		EcDecisionEntity entity = ecRepository.findBySchemeId(schemeId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "EC decision not found"));

		if (entity.getMeetingMinutesFileData() == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "EC meeting minutes file not found");
		}

		return entity.getMeetingMinutesFileData();
	}

	// ---------------- GB FILE DOWNLOAD ----------------
	@Override
	@Transactional(readOnly = true)
	public byte[] downloadGbMinutes(Long schemeId) {

		GbDecisionEntity entity = gbRepository.findBySchemeId(schemeId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "GB decision not found"));

		if (entity.getMeetingMinutesFileData() == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "GB meeting minutes file not found");
		}

		return entity.getMeetingMinutesFileData();
	}

	// ---------------- GB FETCH ----------------
	@Override
	@Transactional(readOnly = true)
	public GbDecisionResponse getGbDecision(Long schemeId) {

		SchemeRoleStatusEntity schemeRoleStatusEntity = this.schemeRoleStatusRepository.findBySchemeId(schemeId)
				.orElse(null);

		LocalDateTime campaUpdatedAt = schemeRoleStatusEntity != null ? schemeRoleStatusEntity.getCampaUpdatedAt()
				: null;

		Optional<SchemeEntity> schemeEntity = this.schemeRepository.findById(schemeId);

		String schemeName = schemeEntity.map(SchemeEntity::getSchemeName).orElse(null);

		String proposalId = "PROP/" + LocalDate.now().getYear() + "/" + schemeId;

		GbDecisionEntity entity = this.gbRepository.findBySchemeId(schemeId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"GB decision not found for scheme ID: " + schemeId));

		// List<GbStateDecisionEntity> states =
		// this.gbStateRepository.findByGbDecisionId(entity.getGbDecisionId());

		List<GbStateDecisionEntity> states = this.gbStateRepository.findByGbDecisionId(entity.getGbDecisionId())
				.stream().filter(state -> Boolean.TRUE.equals(state.getIsSelectedForStateApo()))
				.filter(state -> "APPROVED".equalsIgnoreCase(state.getStateGbDecision())).toList();

		return mapGbResponse(entity, states, campaUpdatedAt, schemeName, proposalId);
	}
}