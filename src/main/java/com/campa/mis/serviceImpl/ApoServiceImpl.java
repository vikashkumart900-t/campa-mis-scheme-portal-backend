
package com.campa.mis.serviceImpl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.campa.mis.dto.request.ApoActivityRequest;
import com.campa.mis.dto.request.ApoComponentRequest;
import com.campa.mis.dto.request.ApoCwlwDecisionRequest;
import com.campa.mis.dto.request.ApoSaveRequest;
import com.campa.mis.dto.request.ApoSubActivityRequest;
import com.campa.mis.dto.request.ApoTargetRequest;
import com.campa.mis.dto.request.ApoYearRequest;
import com.campa.mis.dto.response.ApoActivityResponse;
import com.campa.mis.dto.response.ApoComponentResponse;
import com.campa.mis.dto.response.ApoCwlwDecisionResponse;
import com.campa.mis.dto.response.ApoGetResponse;
import com.campa.mis.dto.response.ApoSaveResponse;
import com.campa.mis.dto.response.ApoSubActivityResponse;
import com.campa.mis.dto.response.ApoTargetResponse;
import com.campa.mis.dto.response.ApoYearResponse;
import com.campa.mis.dto.response.DfoApoSummaryResponse;
import com.campa.mis.dto.response.NominatedStateResponse;
import com.campa.mis.dto.response.StateApoSummaryResponse;
import com.campa.mis.entity.ApoActivityEntity;
import com.campa.mis.entity.ApoComponentEntity;
import com.campa.mis.entity.ApoCwlwDecisionEntity;
import com.campa.mis.entity.ApoSubActivityEntity;
import com.campa.mis.entity.ApoYearEntity;
import com.campa.mis.entity.ApoYearTargetEntity;
import com.campa.mis.entity.SchemeEntity;
import com.campa.mis.entity.StateEntity;
import com.campa.mis.entity.UserAccountEntity;
import com.campa.mis.entity.UserSchemeStateFundEntity;
import com.campa.mis.repo.ApoActivityRepository;
import com.campa.mis.repo.ApoComponentRepository;
import com.campa.mis.repo.ApoCwlwDecisionRepository;
import com.campa.mis.repo.ApoSubActivityRepository;
import com.campa.mis.repo.ApoYearRepository;
import com.campa.mis.repo.ApoYearTargetRepository;
import com.campa.mis.repo.PariveshUserOfficeRepository;
import com.campa.mis.repo.SchemeRepository;
import com.campa.mis.repo.StateRepository;
import com.campa.mis.repo.UserSchemeStateFundRepository;
import com.campa.mis.service.ApoService;
import com.campa.mis.service.CurrentUserService;
import com.campa.mis.service.SchemeService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ApoServiceImpl implements ApoService {

	private final ApoComponentRepository componentRepository;
	private final ApoActivityRepository activityRepository;
	private final ApoSubActivityRepository subActivityRepository;
	private final ApoYearRepository yearRepository;
	private final ApoYearTargetRepository targetRepository;
	private final SchemeRepository schemeRepository;
	private final CurrentUserService currentUserService;
	private final UserSchemeStateFundRepository userSchemeStateFundRepository;
	private final ApoCwlwDecisionRepository apoCwlwDecisionRepository;
	private final SchemeService schemeService;
	private final StateRepository stateRepository;
	private final PariveshUserOfficeRepository pariveshUserOfficeRepository;

	@Override
	@Transactional
	public ApoSaveResponse saveStatedApo(Long schemeId, ApoSaveRequest request) {

		StateEntity state = stateRepository.findByStateNameIgnoreCase(request.stateName())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"Invalid state name: " + request.stateName()));

		String stateCode = state.getStateCode();

		// Validate years
		Map<Integer, String> yearLabels = new HashMap<>();

		for (ApoYearRequest year : request.years()) {

			if (yearLabels.containsKey(year.yearNumber())) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"Duplicate year number: " + year.yearNumber());
			}

			yearLabels.put(year.yearNumber(), year.yearLabel());
		}

		// Delete old APO years and targets
		yearRepository.deleteBySchemeIdAndOfficeId(schemeId, request.officeId());
		yearRepository.flush();

		// Delete old components
		componentRepository.deleteBySchemeIdAndOfficeId(schemeId, request.officeId());
		componentRepository.flush();

		// Prepare and save all years
		List<ApoYearEntity> years = new ArrayList<>();

		for (ApoYearRequest yearRequest : request.years()) {

			ApoYearEntity year = new ApoYearEntity();

			year.setSchemeId(schemeId);
			year.setYearNumber(yearRequest.yearNumber());
			year.setYearLabel(yearRequest.yearLabel());
			year.setOfficeId(request.officeId());
			year.setStateCode(state.getStateCode());

			years.add(year);
		}

		List<ApoYearEntity> savedYears = yearRepository.saveAll(years);

		Map<Integer, Long> yearIdMap = new HashMap<>();

		for (ApoYearEntity year : savedYears) {
			yearIdMap.put(year.getYearNumber(), year.getId());
		}

		// Prepare all components
		List<ApoComponentEntity> components = new ArrayList<>();

		for (ApoComponentRequest componentRequest : request.components()) {

			ApoComponentEntity component = new ApoComponentEntity();

			component.setSchemeId(schemeId);
			component.setComponentName(componentRequest.componentName());
			component.setUnit(componentRequest.unit());
			component.setJustification(componentRequest.justification());
			component.setDisplayOrder(orderOrDefault(componentRequest.displayOrder()));
			component.setOfficeId(request.officeId());
			component.setStateCode(state.getStateCode());

			components.add(component);
		}

		// Save components together
		List<ApoComponentEntity> savedComponents = componentRepository.saveAll(components);

		int totalComponents = savedComponents.size();

		// Prepare component targets and activity mappings
		int totalTargets = 0;

		List<ComponentActivityMapping> activityMappings = new ArrayList<>();

		for (int i = 0; i < savedComponents.size(); i++) {

			ApoComponentEntity savedComponent = savedComponents.get(i);

			ApoComponentRequest componentRequest = request.components().get(i);

			// Component targets
			List<ApoTargetRequest> componentTargets = componentRequest.targets() == null ? List.of()
					: componentRequest.targets();

			totalTargets += saveTargets(componentTargets, savedComponent.getId(), null, yearIdMap);

			// Prepare activity mappings
			if (componentRequest.activities() != null) {

				for (ApoActivityRequest activityRequest : componentRequest.activities()) {

					activityMappings.add(new ComponentActivityMapping(savedComponent, activityRequest));
				}
			}
		}

		// Prepare and save activities
		List<ApoActivityEntity> activities = new ArrayList<>();

		for (ComponentActivityMapping mapping : activityMappings) {

			ApoActivityEntity activity = new ApoActivityEntity();

			activity.setComponentId(mapping.component().getId());
			activity.setActivityName(mapping.request().activityName());
			activity.setDisplayOrder(orderOrDefault(mapping.request().displayOrder()));

			activities.add(activity);
		}

		List<ApoActivityEntity> savedActivities = activityRepository.saveAll(activities);

		int totalActivities = savedActivities.size();

		// Prepare sub-activities and their parent mappings
		List<ApoSubActivityEntity> subActivities = new ArrayList<>();

		List<ActivitySubActivityMapping> subActivityMappings = new ArrayList<>();

		for (int i = 0; i < savedActivities.size(); i++) {

			ApoActivityEntity savedActivity = savedActivities.get(i);

			ApoActivityRequest activityRequest = activityMappings.get(i).request();

			if (activityRequest.subActivities() == null) {
				continue;
			}

			for (ApoSubActivityRequest subRequest : activityRequest.subActivities()) {

				ApoSubActivityEntity subActivity = new ApoSubActivityEntity();

				subActivity.setActivityId(savedActivity.getId());
				subActivity.setSubActivityName(subRequest.subActivityName());
				subActivity.setUnit(subRequest.unit());
				subActivity.setJustification(subRequest.justification());
				subActivity.setDisplayOrder(orderOrDefault(subRequest.displayOrder()));

				subActivities.add(subActivity);

				subActivityMappings.add(new ActivitySubActivityMapping(savedActivity, subRequest));
			}
		}

		// Save all sub-activities together
		List<ApoSubActivityEntity> savedSubActivities = subActivityRepository.saveAll(subActivities);

		int totalSubActivities = savedSubActivities.size();

		// Save sub-activity targets
		for (int i = 0; i < savedSubActivities.size(); i++) {

			ApoSubActivityEntity savedSubActivity = savedSubActivities.get(i);

			ApoSubActivityRequest subRequest = subActivityMappings.get(i).request();

			List<ApoTargetRequest> subTargets = subRequest.targets() == null ? List.of() : subRequest.targets();

			totalTargets += saveTargets(subTargets, null, savedSubActivity.getId(), yearIdMap);
		}

		return new ApoSaveResponse("APO saved successfully.", schemeId, yearIdMap.size(), totalComponents,
				totalActivities, totalSubActivities, totalTargets);
	}

	// SAVE YEAR-WISE TARGETS
	private int saveTargets(List<ApoTargetRequest> targets, Long componentId, Long subActivityId,
			Map<Integer, Long> yearIdMap) {

		if (targets == null || targets.isEmpty()) {
			return 0;
		}

		Set<Integer> usedYears = new HashSet<>();

		for (ApoTargetRequest request : targets) {

			if (!usedYears.add(request.yearNumber())) {

				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"Duplicate target year: " + request.yearNumber());
			}

			Long yearId = yearIdMap.get(request.yearNumber());

			if (yearId == null) {

				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"Invalid year number in target: " + request.yearNumber());
			}

			ApoYearTargetEntity target = new ApoYearTargetEntity();

			target.setYearId(yearId);
			target.setComponentId(componentId);
			target.setSubActivityId(subActivityId);

			target.setPhysicalTarget(request.physicalTarget() == null ? BigDecimal.ZERO : request.physicalTarget());

			target.setFinancialTarget(request.financialTarget() == null ? BigDecimal.ZERO : request.financialTarget());

			this.targetRepository.save(target);
		}

		return targets.size();
	}

	// DISPLAY ORDER
	private Integer orderOrDefault(Integer order) {

		return order == null ? 1 : order;
	}

	@Override
	@Transactional(readOnly = true)
	public ApoGetResponse getStateApo(Long schemeId, Long officeId) {

		// Get logged-in user's office IDs
		Long[] officeIds = currentUserService.getLoggedInUserOfficeId();

		if (officeIds == null || officeIds.length == 0) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Office ID not found for logged-in user");
		}

		// Fetch components and years for assigned offices only
		List<ApoComponentEntity> components = new ArrayList<>();
		List<ApoYearEntity> years = new ArrayList<>();

//		for (Long officeId1 : officeIds) {
//
//			components.addAll(componentRepository.findBySchemeIdAndOfficeIdOrderByDisplayOrderAsc(schemeId, officeId1));
//
//			years.addAll(yearRepository.findBySchemeIdAndOfficeIdOrderByYearNumber(schemeId, officeId1));
//		}

		components.addAll(componentRepository.findBySchemeIdAndOfficeIdOrderByDisplayOrderAsc(schemeId, officeId));

		years.addAll(yearRepository.findBySchemeIdAndOfficeIdOrderByYearNumber(schemeId, officeId));

		if (components.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"APO components not found for schemeId: " + schemeId);
		}

		if (years.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "APO years not found for schemeId: " + schemeId);
		}

		// Component IDs
		List<Long> componentIds = components.stream().map(ApoComponentEntity::getId).toList();

		// Year ID -> Year Number mapping
		Map<Long, Integer> yearNumberMap = years.stream()
				.collect(Collectors.toMap(ApoYearEntity::getId, ApoYearEntity::getYearNumber));

		// Fetch targets only for selected office years
		List<Long> yearIds = years.stream().map(ApoYearEntity::getId).toList();

		List<ApoYearTargetEntity> targets = targetRepository.findByYearIdIn(yearIds);

		Map<Long, List<ApoYearTargetEntity>> componentTargetMap = targets.stream()
				.filter(t -> t.getComponentId() != null)
				.collect(Collectors.groupingBy(ApoYearTargetEntity::getComponentId));

		Map<Long, List<ApoYearTargetEntity>> subActivityTargetMap = targets.stream()
				.filter(t -> t.getSubActivityId() != null)
				.collect(Collectors.groupingBy(ApoYearTargetEntity::getSubActivityId));

		// Fetch activities for selected components
		List<ApoActivityEntity> activities = activityRepository.findByComponentIdInOrderByDisplayOrderAsc(componentIds);

		Map<Long, List<ApoActivityEntity>> activityMap = activities.stream()
				.collect(Collectors.groupingBy(ApoActivityEntity::getComponentId));

		// Fetch sub-activities
		List<Long> activityIds = activities.stream().map(ApoActivityEntity::getId).toList();

		List<ApoSubActivityEntity> subActivities = activityIds.isEmpty() ? List.of()
				: subActivityRepository.findByActivityIdInOrderByDisplayOrderAsc(activityIds);

		Map<Long, List<ApoSubActivityEntity>> subActivityMap = subActivities.stream()
				.collect(Collectors.groupingBy(ApoSubActivityEntity::getActivityId));

		// Build component response
		List<ApoComponentResponse> componentResponses = components.stream().map(component -> {

			List<ApoTargetResponse> componentTargets = mapTargets(componentTargetMap.get(component.getId()),
					yearNumberMap);

			List<ApoActivityResponse> activityResponses = activityMap.getOrDefault(component.getId(), List.of())
					.stream().map(activity -> {

						List<ApoSubActivityResponse> subResponses = subActivityMap
								.getOrDefault(activity.getId(), List.of()).stream()
								.map(sub -> new ApoSubActivityResponse(sub.getId(), sub.getSubActivityName(),
										sub.getUnit(), sub.getJustification(), sub.getDisplayOrder(),
										mapTargets(subActivityTargetMap.get(sub.getId()), yearNumberMap)))
								.toList();

						return new ApoActivityResponse(activity.getId(), activity.getActivityName(),
								activity.getDisplayOrder(), subResponses);
					}).toList();

			return new ApoComponentResponse(component.getId(), component.getComponentName(), component.getUnit(),
					component.getJustification(), component.getDisplayOrder(), componentTargets, activityResponses);

		}).toList();

		// Build year response
		List<ApoYearResponse> yearResponses = years.stream()
				.map(year -> new ApoYearResponse(year.getId(), year.getYearNumber(), year.getYearLabel())).toList();

		return new ApoGetResponse(schemeId, yearResponses, componentResponses);
	}

	// MAP TARGETS
	private List<ApoTargetResponse> mapTargets(List<ApoYearTargetEntity> targets, Map<Long, Integer> yearNumberMap) {

		if (targets == null || targets.isEmpty()) {
			return List.of();
		}

		return targets.stream()
				.sorted(Comparator
						.comparing(target -> yearNumberMap.getOrDefault(target.getYearId(), Integer.MAX_VALUE)))
				.map(target -> new ApoTargetResponse(yearNumberMap.get(target.getYearId()), target.getPhysicalTarget(),
						target.getFinancialTarget()))
				.toList();
	}

	@Override
	public DfoApoSummaryResponse getDfoApoListing(Long schemeId) {

		// Get logged-in DFO details
		Long[] officeId = currentUserService.getLoggedInUserOfficeId();
		List<Long> officeIds = Arrays.asList(officeId);

		UserAccountEntity loggedInUser = currentUserService.getLoggedInUserAccount();

		String email = loggedInUser.getEmail();

		Long userId = loggedInUser.getUserId();

		List<StateEntity> states = schemeService.getAllStates();

		List<String> stateCodes = states.stream().map(StateEntity::getStateCode).filter(Objects::nonNull).toList();

		// Validate Scheme
		SchemeEntity scheme = schemeRepository.findById(schemeId).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme not found with ID: " + schemeId));

		// Get state code from user_scheme_state_funds
		List<UserSchemeStateFundEntity> stateFundRecord = userSchemeStateFundRepository
				.findBySchemeIdAndStateCodeIn(schemeId, stateCodes);

		if (stateFundRecord.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "State fund allocation not found for this scheme");
		}

		String stateCode = stateFundRecord.get(0).getStateCode();

		// Get total active state fund for scheme and state
		BigDecimal totalStateFund = userSchemeStateFundRepository.getTotalStateFund(schemeId, stateCode);
		// Get DFO APO components
		List<ApoComponentEntity> apoComponents = new ArrayList<>();

		for (Long office : officeIds) {
			apoComponents.addAll(componentRepository.findBySchemeIdAndOfficeId(schemeId, office));
		}
		// Get last updated date
		LocalDateTime lastUpdatedAt = apoComponents.stream().map(ApoComponentEntity::getUpdatedAt)
				.filter(Objects::nonNull).max(LocalDateTime::compareTo).orElse(null);

		String status = lastUpdatedAt != null ? "Success" : "Failure";

		// Generate proposal ID
		int currentYear = LocalDate.now().getYear();

		String proposalId = "PROP/" + currentYear + "/" + schemeId;

		return new DfoApoSummaryResponse(schemeId, proposalId, scheme.getSchemeName(), totalStateFund, lastUpdatedAt,
				status, email, officeIds.get(0), stateCode);
	}

	@Override
	public List<StateApoSummaryResponse> getCwlwApoListingStatus(Long schemeId) {

		// Get logged-in CWLW office IDs
		Long[] officeIds = currentUserService.getLoggedInUserOfficeId();

		String roleCode = currentUserService.getLoggedInUserRoleCode();

		UserAccountEntity loggedInUser = currentUserService.getLoggedInUserAccount();

		String email = loggedInUser.getEmail();

		Long userId = loggedInUser.getUserId();

		if (officeIds == null || officeIds.length == 0) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No office assigned to this user");
		}

		// Get state fund for state wise for state hod only

		Optional<UserSchemeStateFundEntity> fundRecord = userSchemeStateFundRepository
				.findByUserIdAndSchemeIdAndIsActive(userId, schemeId, true);

		// Validate scheme
		SchemeEntity scheme = schemeRepository.findById(schemeId).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme not found with ID: " + schemeId));

		if (fundRecord.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"State fund record not found for this user and scheme");
		}

		BigDecimal stateFund = fundRecord.map(UserSchemeStateFundEntity::getStateFund).orElse(BigDecimal.ZERO);

		String stateCode = fundRecord.map(UserSchemeStateFundEntity::getStateCode).orElse("N/A");

		Optional<StateEntity> states = this.stateRepository.findByStateCode(stateCode);

		// Generate proposal ID
		int currentYear = LocalDate.now().getYear();
		String proposalId = "PROP/" + currentYear + "/" + schemeId;

		// Generate office-wise APO listing
		List<StateApoSummaryResponse> response = new ArrayList<>();

		for (Long officeId : officeIds) {

			List<ApoComponentEntity> apoComponents = componentRepository.findBySchemeIdAndOfficeId(schemeId, officeId);

			if ((apoComponents == null || apoComponents.isEmpty())) {
				continue;
			}

			// Last updated date
			LocalDateTime lastUpdatedAt = apoComponents.stream().map(ApoComponentEntity::getUpdatedAt)
					.filter(Objects::nonNull).max(LocalDateTime::compareTo)
					.or(() -> fundRecord.map(UserSchemeStateFundEntity::getUpdatedAt).filter(Objects::nonNull))
					.orElseGet(LocalDateTime::now);

			// Get role-wise decisions
			ApoCwlwDecisionEntity decision = apoCwlwDecisionRepository.findBySchemeIdAndStateCodeAndOfficeId(schemeId,
					stateCode, officeId);

			String cwlwStatus = "Pending";

			if (decision != null) {

				cwlwStatus = decision.getCwlwDecision() != null ? decision.getCwlwDecision() : "Pending";

			}

			String officeName = pariveshUserOfficeRepository.findDistinctOfficeNameByOfficeId(officeId).orElse("N/A");

			response.add(new StateApoSummaryResponse(schemeId, proposalId, scheme.getSchemeName(), stateFund,
					lastUpdatedAt, cwlwStatus, decision.getPdDecision(), decision.getCampaDecision(), officeId,
					officeName, stateCode, states.get().getStateName()));
		}

		return response;
	}

	@Override
	@Transactional(readOnly = true)
	public List<StateApoSummaryResponse> getPdCampaListingStatus(Long schemeId) {

		String roleCode = currentUserService.getLoggedInUserRoleCode();

		if (!"PD".equalsIgnoreCase(roleCode) && !"NATIONAL_CAMPA".equalsIgnoreCase(roleCode)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only PD and NATIONAL_CAMPA can access this API");
		}

		SchemeEntity scheme = schemeRepository.findById(schemeId).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme not found with ID: " + schemeId));

		List<UserSchemeStateFundEntity> fundRecords = userSchemeStateFundRepository
				.findAllBySchemeIdAndIsActiveTrue(schemeId);

		Map<String, StateEntity> stateMap = stateRepository.findAll().stream().collect(
				Collectors.toMap(StateEntity::getStateCode, Function.identity(), (existing, replacement) -> existing));

		int currentYear = LocalDate.now().getYear();
		String proposalId = "PROP/" + currentYear + "/" + schemeId;

		List<StateApoSummaryResponse> response = new ArrayList<>();

		for (UserSchemeStateFundEntity fundRecord : fundRecords) {

			String stateCode = fundRecord.getStateCode();

			StateEntity state = stateMap.get(stateCode);

			if (state == null) {
				continue;
			}

			BigDecimal stateFund = fundRecord.getStateFund() != null ? fundRecord.getStateFund() : BigDecimal.ZERO;

			List<ApoCwlwDecisionEntity> decisions = apoCwlwDecisionRepository.findAllBySchemeIdAndStateCode(schemeId,
					stateCode);

			LocalDateTime lastUpdatedAt = fundRecord.getUpdatedAt() != null ? fundRecord.getUpdatedAt()
					: LocalDateTime.now();

			if (decisions.isEmpty()) {

//				response.add(new StateApoSummaryResponse(schemeId, proposalId, scheme.getSchemeName(), stateFund,
//						lastUpdatedAt, "Pending", "Pending", "Pending", null, stateCode, state.getStateName()));

			} else {

				// Add separate response for every decision record
				for (ApoCwlwDecisionEntity decision : decisions) {

					Long officeId = decision.getOfficeId();

					String cwlwStatus = decision.getCwlwDecision() != null ? decision.getCwlwDecision() : "Pending";

					String pdStatus = decision.getPdDecision() != null ? decision.getPdDecision() : "Pending";

					String campaStatus = decision.getCampaDecision() != null ? decision.getCampaDecision() : "Pending";

					String officeName = pariveshUserOfficeRepository.findDistinctOfficeNameByOfficeId(officeId)
							.orElse("N/A");

					response.add(new StateApoSummaryResponse(schemeId, proposalId, scheme.getSchemeName(), stateFund,
							lastUpdatedAt, cwlwStatus, pdStatus, campaStatus, officeId, officeName, stateCode,
							state.getStateName()));
				}
			}
		}

		return response;
	}

	@Override
	@Transactional
	public List<ApoCwlwDecisionResponse> saveStateApoDecision(List<ApoCwlwDecisionRequest> requests) {

		if (requests == null || requests.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request list cannot be empty");
		}

		Long[] assignedOfficeIds = currentUserService.getLoggedInUserOfficeId();

		String roleCode = currentUserService.getLoggedInUserRoleCode();

		List<ApoCwlwDecisionResponse> responses = new ArrayList<>();

		for (ApoCwlwDecisionRequest request : requests) {

			schemeRepository.findById(request.schemeId()).orElseThrow(
					() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme not found: " + request.schemeId()));

			ApoCwlwDecisionEntity apoCwlwDecisionEntity;

			switch (roleCode.toUpperCase()) {

			case "FC_DFO", "STATE_HOD" -> {

				if (assignedOfficeIds == null || !Arrays.asList(assignedOfficeIds).contains(request.officeId())) {

					throw new ResponseStatusException(HttpStatus.FORBIDDEN,
							"You are not authorized for office: " + request.officeId());
				}

				apoCwlwDecisionEntity = apoCwlwDecisionRepository
						.findBySchemeIdAndOfficeId(request.schemeId(), request.officeId())
						.orElseGet(ApoCwlwDecisionEntity::new);

				apoCwlwDecisionEntity.setSchemeId(request.schemeId());
				apoCwlwDecisionEntity.setStateCode(request.stateCode());
				apoCwlwDecisionEntity.setOfficeId(request.officeId());

				if ("STATE_HOD".equalsIgnoreCase(roleCode)) {

					validateDecision(request.cwlwDecision(), request.cwlwRemarks());

					apoCwlwDecisionEntity.setCwlwDecision(request.cwlwDecision().trim().toUpperCase());

					apoCwlwDecisionEntity.setCwlwRemarks(request.cwlwRemarks().trim());

				} else {
					throw new ResponseStatusException(HttpStatus.FORBIDDEN,
							"DFO is not authorized to update CWLW decisions");
				}
			}

			case "PD" -> {

				apoCwlwDecisionEntity = apoCwlwDecisionRepository
						.findBySchemeIdAndStateCodeIn(request.schemeId(), List.of(request.stateCode())).stream()
						.findFirst().orElseGet(ApoCwlwDecisionEntity::new);

				apoCwlwDecisionEntity.setSchemeId(request.schemeId());
				apoCwlwDecisionEntity.setStateCode(request.stateCode());

				validateDecision(request.pdDecision(), request.pdRemarks());

				apoCwlwDecisionEntity.setPdDecision(request.pdDecision().trim().toUpperCase());

				apoCwlwDecisionEntity.setPdRemarks(request.pdRemarks().trim());
			}

			case "NATIONAL_CAMPA" -> {

				apoCwlwDecisionEntity = apoCwlwDecisionRepository
						.findBySchemeIdAndStateCodeIn(request.schemeId(), List.of(request.stateCode())).stream()
						.findFirst().orElseGet(ApoCwlwDecisionEntity::new);

				apoCwlwDecisionEntity.setSchemeId(request.schemeId());
				apoCwlwDecisionEntity.setStateCode(request.stateCode());

				validateDecision(request.campaDecision(), request.campaRemarks());

				apoCwlwDecisionEntity.setCampaDecision(request.campaDecision().trim().toUpperCase());
				apoCwlwDecisionEntity.setCampaRemarks(request.campaRemarks().trim());
			}

			default ->
				throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not authorized to save this decision");
			}

			apoCwlwDecisionEntity = apoCwlwDecisionRepository.save(apoCwlwDecisionEntity);

			responses.add(new ApoCwlwDecisionResponse(apoCwlwDecisionEntity.getId(),
					apoCwlwDecisionEntity.getSchemeId(), apoCwlwDecisionEntity.getOfficeId(),
					apoCwlwDecisionEntity.getCwlwDecision(), apoCwlwDecisionEntity.getCwlwRemarks(),
					apoCwlwDecisionEntity.getPdDecision(), apoCwlwDecisionEntity.getPdRemarks(),
					apoCwlwDecisionEntity.getCampaDecision(), apoCwlwDecisionEntity.getCampaRemarks()));
		}

		return responses;
	}

	private void validateDecision(String decision, String remarks) {

		if (decision == null || decision.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Decision is required");
		}

		if (remarks == null || remarks.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Remarks are required");
		}

		if (remarks.trim().split("\\s+").length > 500) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Remarks cannot exceed 500 words");
		}
	}

	@Override
	@Transactional(readOnly = true)
	public List<NominatedStateResponse> getNominatedStates(Long schemeId) {

		List<UserSchemeStateFundEntity> fundRecords = userSchemeStateFundRepository
				.findAllBySchemeIdAndIsActiveTrue(schemeId);

		if (fundRecords.isEmpty()) {
			return List.of();
		}

		List<String> stateCodes = fundRecords.stream().map(UserSchemeStateFundEntity::getStateCode)
				.filter(Objects::nonNull).distinct().toList();

		if (stateCodes.isEmpty()) {
			return List.of();
		}

		return stateRepository.findAllByStateCodeInAndIsActiveTrue(stateCodes).stream()
				.map(state -> new NominatedStateResponse(state.getStateCode(), state.getStateName())).toList();
	}

	private record ComponentActivityMapping(ApoComponentEntity component, ApoActivityRequest request) {
	}

	private record ActivitySubActivityMapping(ApoActivityEntity activity, ApoSubActivityRequest request) {
	}

}
