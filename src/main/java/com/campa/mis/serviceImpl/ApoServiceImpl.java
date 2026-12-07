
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
import com.campa.mis.dto.response.StateApoSummaryResponse;
import com.campa.mis.entity.ApoActivityEntity;
import com.campa.mis.entity.ApoComponentEntity;
import com.campa.mis.entity.ApoCwlwDecisionEntity;
import com.campa.mis.entity.ApoSubActivityEntity;
import com.campa.mis.entity.ApoYearEntity;
import com.campa.mis.entity.ApoYearTargetEntity;
import com.campa.mis.entity.SchemeEntity;
import com.campa.mis.entity.UserAccountEntity;
import com.campa.mis.entity.UserSchemeStateFundEntity;
import com.campa.mis.repo.ApoActivityRepository;
import com.campa.mis.repo.ApoComponentRepository;
import com.campa.mis.repo.ApoCwlwDecisionRepository;
import com.campa.mis.repo.ApoSubActivityRepository;
import com.campa.mis.repo.ApoYearRepository;
import com.campa.mis.repo.ApoYearTargetRepository;
import com.campa.mis.repo.SchemeRepository;
import com.campa.mis.repo.UserAccountRepository;
import com.campa.mis.repo.UserSchemeStateFundRepository;
import com.campa.mis.service.ApoService;
import com.campa.mis.service.CurrentUserService;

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

	@Override
	@Transactional
	public ApoSaveResponse saveApo(Long schemeId, ApoSaveRequest request) {

		// STEP 1: Validate years
		Map<Integer, String> yearLabels = new HashMap<>();

		for (ApoYearRequest year : request.years()) {

			if (yearLabels.containsKey(year.yearNumber())) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"Duplicate year number: " + year.yearNumber());
			}

			yearLabels.put(year.yearNumber(), year.yearLabel());
		}

		// STEP 2: Delete old APO years and targets
		yearRepository.deleteBySchemeId(schemeId);
		yearRepository.flush();

		// STEP 3: Delete old components
		componentRepository.deleteBySchemeId(schemeId);
		componentRepository.flush();

		// STEP 4: Prepare and save all years
		List<ApoYearEntity> years = new ArrayList<>();

		for (ApoYearRequest yearRequest : request.years()) {

			ApoYearEntity year = new ApoYearEntity();

			year.setSchemeId(schemeId);
			year.setYearNumber(yearRequest.yearNumber());
			year.setYearLabel(yearRequest.yearLabel());

			years.add(year);
		}

		List<ApoYearEntity> savedYears = yearRepository.saveAll(years);

		Map<Integer, Long> yearIdMap = new HashMap<>();

		for (ApoYearEntity year : savedYears) {
			yearIdMap.put(year.getYearNumber(), year.getId());
		}

		// STEP 5: Prepare all components
		List<ApoComponentEntity> components = new ArrayList<>();

		for (ApoComponentRequest componentRequest : request.components()) {

			ApoComponentEntity component = new ApoComponentEntity();

			component.setSchemeId(schemeId);
			component.setComponentName(componentRequest.componentName());
			component.setUnit(componentRequest.unit());
			component.setJustification(componentRequest.justification());
			component.setDisplayOrder(orderOrDefault(componentRequest.displayOrder()));

			components.add(component);
		}

		// Save components together
		List<ApoComponentEntity> savedComponents = componentRepository.saveAll(components);

		int totalComponents = savedComponents.size();

		// STEP 6: Prepare component targets and activity mappings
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

		// STEP 7: Prepare and save activities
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

		// STEP 8: Prepare sub-activities and their parent mappings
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

		// STEP 9: Save sub-activity targets
		for (int i = 0; i < savedSubActivities.size(); i++) {

			ApoSubActivityEntity savedSubActivity = savedSubActivities.get(i);

			ApoSubActivityRequest subRequest = subActivityMappings.get(i).request();

			List<ApoTargetRequest> subTargets = subRequest.targets() == null ? List.of() : subRequest.targets();

			totalTargets += saveTargets(subTargets, null, savedSubActivity.getId(), yearIdMap);
		}

		// STEP 10: Return response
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
	public ApoGetResponse getApo(Long schemeId) {

		// 1. Get logged-in user's office IDs
		Long[] officeIds = currentUserService.getLoggedInUserOfficeId();

		// 2. Get components for all assigned offices
		List<ApoComponentEntity> components = new ArrayList<>();

		for (Long officeId : officeIds) {
			components.addAll(componentRepository.findBySchemeIdAndOfficeIdOrderByDisplayOrderAsc(schemeId, officeId));
		}

		// 3. Validate APO data
		if (components.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"APO data not found for this office and schemeId: " + schemeId);
		}

		// 4. Get component IDs
		List<Long> componentIds = components.stream().map(ApoComponentEntity::getId).toList();

		// 5. Get years
		// IMPORTANT: Years must also be office-specific or linked to these components.
		List<ApoYearEntity> years = yearRepository.findBySchemeIdOrderByYearNumber(schemeId);

		if (years.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "APO years not found for schemeId: " + schemeId);
		}

		// 6. Create year ID -> year number mapping
		Map<Long, Integer> yearNumberMap = years.stream()
				.collect(Collectors.toMap(ApoYearEntity::getId, ApoYearEntity::getYearNumber));

		// 7. Get targets for years
		List<Long> yearIds = years.stream().map(ApoYearEntity::getId).toList();

		List<ApoYearTargetEntity> targets = targetRepository.findByYearIdIn(yearIds);

		// 8. Group component-level targets
		Map<Long, List<ApoYearTargetEntity>> componentTargetMap = targets.stream()
				.filter(t -> t.getComponentId() != null)
				.collect(Collectors.groupingBy(ApoYearTargetEntity::getComponentId));

		// 9. Group sub-activity targets
		Map<Long, List<ApoYearTargetEntity>> subActivityTargetMap = targets.stream()
				.filter(t -> t.getSubActivityId() != null)
				.collect(Collectors.groupingBy(ApoYearTargetEntity::getSubActivityId));

		// 10. Get activities only for office-filtered components
		List<ApoActivityEntity> activities = activityRepository.findByComponentIdInOrderByDisplayOrderAsc(componentIds);

		Map<Long, List<ApoActivityEntity>> activityMap = activities.stream()
				.collect(Collectors.groupingBy(ApoActivityEntity::getComponentId));

		// 11. Get sub-activities
		List<Long> activityIds = activities.stream().map(ApoActivityEntity::getId).toList();

		List<ApoSubActivityEntity> subActivities = activityIds.isEmpty() ? List.of()
				: subActivityRepository.findByActivityIdInOrderByDisplayOrderAsc(activityIds);

		Map<Long, List<ApoSubActivityEntity>> subActivityMap = subActivities.stream()
				.collect(Collectors.groupingBy(ApoSubActivityEntity::getActivityId));

		// 12. Build nested response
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

		// 13. Map years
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
	public StateApoSummaryResponse getDfoApoListing(Long schemeId) {

		// 1. Get logged-in DFO details
		Long[] officeId = currentUserService.getLoggedInUserOfficeId();
		List<Long> officeIds = Arrays.asList(officeId);

		UserAccountEntity loggedInUser = currentUserService.getLoggedInUserAccount();

		String email = loggedInUser.getEmail();

		Long userId = loggedInUser.getUserId();

		// 2. Validate Scheme
		SchemeEntity scheme = schemeRepository.findById(schemeId).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme not found with ID: " + schemeId));

		// 3. Get state code from user_scheme_state_funds
		UserSchemeStateFundEntity stateFundRecord = userSchemeStateFundRepository
				.findByUserIdAndSchemeIdAndIsActiveTrue(userId, schemeId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"Active state fund allocation not found for this user and scheme"));

		String stateCode = stateFundRecord.getStateCode();

		// 4. Get total active state fund for scheme and state
		BigDecimal totalStateFund = userSchemeStateFundRepository.getTotalStateFund(schemeId, stateCode);
		// 5. Get DFO APO components
		List<ApoComponentEntity> apoComponents = new ArrayList<>();

		for (Long office : officeIds) {
			apoComponents.addAll(componentRepository.findBySchemeIdAndOfficeId(schemeId, office));
		}
		// 6. Get last updated date
		LocalDateTime lastUpdatedAt = apoComponents.stream().map(ApoComponentEntity::getUpdatedAt)
				.filter(Objects::nonNull).max(LocalDateTime::compareTo).orElse(null);

		String status = lastUpdatedAt != null ? "Success" : "Failure";

		// 7. Generate proposal ID
		int currentYear = LocalDate.now().getYear();

		String proposalId = "PROP/" + currentYear + "/" + schemeId;

		// 8. Final response
		return new StateApoSummaryResponse(schemeId, proposalId, scheme.getSchemeName(), totalStateFund, lastUpdatedAt,
				status, email, officeIds.get(0), stateCode);
	}

	@Override
	public List<StateApoSummaryResponse> getCwlwApoListing(Long schemeId) {

		// 1. Get logged-in CWLW office IDs
		Long[] officeIds = currentUserService.getLoggedInUserOfficeId();

		// 2. Validate scheme
		SchemeEntity scheme = schemeRepository.findById(schemeId).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme not found with ID: " + schemeId));

		// 3. Get state fund
		Optional<UserSchemeStateFundEntity> fundRecord = userSchemeStateFundRepository
				.findBySchemeIdAndIsActiveTrue(schemeId);

		BigDecimal stateFund = fundRecord.map(UserSchemeStateFundEntity::getStateFund).orElse(BigDecimal.ZERO);
		String stateCode = fundRecord.map(UserSchemeStateFundEntity::getStateCode).orElse("N/A");

		// 4. Generate proposal ID
		int currentYear = LocalDate.now().getYear();
		String proposalId = "PROP/" + currentYear + "/" + schemeId;

		// 5. Get office-wise APO summary
		List<StateApoSummaryResponse> response = new ArrayList<>();

		for (Long officeId : officeIds) {

			List<ApoComponentEntity> apoComponents = componentRepository.findBySchemeIdAndOfficeId(schemeId, officeId);

			if (apoComponents == null || apoComponents.isEmpty()) {
				continue;
			}

			LocalDateTime lastUpdatedAt = apoComponents.stream().map(ApoComponentEntity::getUpdatedAt)
					.filter(Objects::nonNull).max(LocalDateTime::compareTo).orElse(null);

			// Get CWLW decision
			ApoCwlwDecisionEntity decision = apoCwlwDecisionRepository.findBySchemeIdAndOfficeId(schemeId, officeId)
					.orElse(null);

			String status;

			if (decision != null && "APPROVE_FORWARD_TO_PD".equalsIgnoreCase(decision.getDecision())) {
				status = "APPROVE_FORWARD_TO_PD";
			} else if (decision != null && "RETURN_TO_DFO".equalsIgnoreCase(decision.getDecision())) {
				status = "RETURN_TO_DFO";
			} else {
				status = "Pending";
			}

			response.add(new StateApoSummaryResponse(schemeId, proposalId, scheme.getSchemeName(), stateFund,
					lastUpdatedAt, status, "CWLW User", officeId, stateCode));
		}
		return response;
	}

	@Override
	@Transactional
	public List<ApoCwlwDecisionResponse> saveCwlwDecision(List<ApoCwlwDecisionRequest> requests) {

		Long[] assignedOfficeIds = currentUserService.getLoggedInUserOfficeId();

		List<ApoCwlwDecisionResponse> responses = new ArrayList<>();

		for (ApoCwlwDecisionRequest request : requests) {

			// 1. Validate scheme
			schemeRepository.findById(request.schemeId()).orElseThrow(
					() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme not found: " + request.schemeId()));

			// 2. Validate office authorization
			if (assignedOfficeIds == null || !Arrays.asList(assignedOfficeIds).contains(request.officeId())) {
				throw new ResponseStatusException(HttpStatus.FORBIDDEN,
						"You are not authorized for office: " + request.officeId());
			}

			// 3. Validate decision
			String decision = request.decision().trim().toUpperCase();

			if (!"APPROVE_FORWARD_TO_PD".equals(decision) && !"RETURN_TO_DFO".equals(decision)) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"Invalid decision value: " + request.decision() + ". Must be either 'APPROVED' or 'RETURNED'.");
			}

			// 4. Validate remarks (maximum 500 words)
			String remarks = request.remarks().trim();

			if (remarks.split("\\s+").length > 500) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Remarks cannot exceed 500 words.");
			}

			// 5. Find existing decision or create new
			ApoCwlwDecisionEntity cwlwDecisionEntity = apoCwlwDecisionRepository
					.findBySchemeIdAndOfficeId(request.schemeId(), request.officeId())
					.orElseGet(ApoCwlwDecisionEntity::new);

			cwlwDecisionEntity.setSchemeId(request.schemeId());
			cwlwDecisionEntity.setOfficeId(request.officeId());
			cwlwDecisionEntity.setDecision(decision);
			cwlwDecisionEntity.setRemarks(remarks);
			cwlwDecisionEntity.setStateCode(request.stateCode());

			// 6. Save
			cwlwDecisionEntity = apoCwlwDecisionRepository.save(cwlwDecisionEntity);

			responses.add(new ApoCwlwDecisionResponse(cwlwDecisionEntity.getId(), cwlwDecisionEntity.getSchemeId(),
					cwlwDecisionEntity.getOfficeId(), cwlwDecisionEntity.getDecision(),
					cwlwDecisionEntity.getRemarks()));
		}

		return responses;
	}

	private record ComponentActivityMapping(ApoComponentEntity component, ApoActivityRequest request) {
	}

	private record ActivitySubActivityMapping(ApoActivityEntity activity, ApoSubActivityRequest request) {
	}

}
