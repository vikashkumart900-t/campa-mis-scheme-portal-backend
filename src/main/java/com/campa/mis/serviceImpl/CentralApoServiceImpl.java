package com.campa.mis.serviceImpl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.campa.mis.dto.request.ApoActivityRequest;
import com.campa.mis.dto.request.ApoComponentRequest;
import com.campa.mis.dto.request.ApoSaveRequest;
import com.campa.mis.dto.request.ApoSubActivityRequest;
import com.campa.mis.dto.request.ApoTargetRequest;
import com.campa.mis.dto.request.ApoYearRequest;
import com.campa.mis.dto.request.CentralApoDecisionRequest;
import com.campa.mis.dto.response.ApoActivityResponse;
import com.campa.mis.dto.response.ApoComponentResponse;
import com.campa.mis.dto.response.ApoGetResponse;
import com.campa.mis.dto.response.ApoSaveResponse;
import com.campa.mis.dto.response.ApoSubActivityResponse;
import com.campa.mis.dto.response.ApoTargetResponse;
import com.campa.mis.dto.response.ApoYearResponse;
import com.campa.mis.dto.response.CentralApoListingResponse;
import com.campa.mis.entity.CentralApoComponentEntity;
import com.campa.mis.entity.CentralApoDecisionEntity;
import com.campa.mis.entity.CentralApoActivityEntity;
import com.campa.mis.entity.CentralApoSubActivityEntity;
import com.campa.mis.entity.CentralApoYearEntity;
import com.campa.mis.entity.CentralApoYearTargetEntity;
import com.campa.mis.entity.SchemeEntity;
import com.campa.mis.repo.CentralApoComponentRepository;
import com.campa.mis.repo.CentralApoDecisionRepository;
import com.campa.mis.repo.CentralApoActivityRepository;
import com.campa.mis.repo.CentralApoSubActivityRepository;
import com.campa.mis.repo.CentralApoYearRepository;
import com.campa.mis.repo.CentralApoYearTargetRepository;
import com.campa.mis.repo.SchemeRepository;
import com.campa.mis.service.CentralApoService;
import com.campa.mis.service.CurrentUserService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CentralApoServiceImpl implements CentralApoService {

	private final CentralApoComponentRepository componentRepository;
	private final CentralApoActivityRepository activityRepository;
	private final CentralApoSubActivityRepository subActivityRepository;
	private final CentralApoYearRepository yearRepository;
	private final CentralApoYearTargetRepository targetRepository;
	private final CentralApoDecisionRepository centralApoDecisionRepository;
	private final SchemeRepository schemeRepository;
	private final CurrentUserService currentUserService;

	// CREATE / UPDATE CENTRAL APO
	@Override
	@Transactional
	public ApoSaveResponse saveCentralApo(Long schemeId, Long organizationId, ApoSaveRequest request) {

		LocalDateTime now = LocalDateTime.now();

		List<ApoYearRequest> years = request.years() == null ? List.of() : request.years();

		List<ApoComponentRequest> components = request.components() == null ? List.of() : request.components();

		// Validate duplicate years

		long distinctYears = years.stream().map(ApoYearRequest::yearNumber).distinct().count();

		if (distinctYears != years.size()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Duplicate year number found");
		}

		// Delete existing APO data

		deleteExistingCentralApo(schemeId, organizationId);

		// Save years

		Map<Integer, Long> yearIdMap = new HashMap<>();

		for (ApoYearRequest yearRequest : years) {

			CentralApoYearEntity year = new CentralApoYearEntity();

			year.setSchemeId(schemeId);
			year.setYearNumber(yearRequest.yearNumber());
			year.setFinancialYear(yearRequest.yearLabel());
			year.setCreatedAt(now);
			year.setUpdatedAt(now);
			year.setOrganizationId(organizationId);

			CentralApoYearEntity savedYear = yearRepository.save(year);

			yearIdMap.put(savedYear.getYearNumber(), savedYear.getId());
		}

		// Save components, activities and sub-activities

		int totalActivities = 0;
		int totalSubActivities = 0;
		int totalTargets = 0;

		for (ApoComponentRequest componentRequest : components) {

			// Save component

			CentralApoComponentEntity component = new CentralApoComponentEntity();

			component.setSchemeId(schemeId);
			component.setComponentName(componentRequest.componentName());
			component.setUnit(componentRequest.unit());
			component.setJustification(componentRequest.justification());
			component.setDisplayOrder(componentRequest.displayOrder());
			component.setCreatedAt(now);
			component.setUpdatedAt(now);
			component.setOrganizationId(organizationId);

			CentralApoComponentEntity savedComponent = componentRepository.save(component);

			// Save component-level targets

			if (componentRequest.targets() != null) {

				for (ApoTargetRequest targetRequest : componentRequest.targets()) {

					CentralApoYearTargetEntity target = createTarget(savedComponent.getId(), null, null, targetRequest,
							yearIdMap, now);

					targetRepository.save(target);
					totalTargets++;
				}
			}

			// Save activities

			if (componentRequest.activities() == null) {
				continue;
			}

			for (ApoActivityRequest activityRequest : componentRequest.activities()) {

				CentralApoActivityEntity activity = new CentralApoActivityEntity();

				activity.setComponentId(savedComponent.getId());
				activity.setActivityName(activityRequest.activityName());
				activity.setDisplayOrder(activityRequest.displayOrder());
				activity.setCreatedAt(now);
				activity.setUpdatedAt(now);

				CentralApoActivityEntity savedActivity = activityRepository.save(activity);

				totalActivities++;

				// Save sub-activities

				if (activityRequest.subActivities() == null) {
					continue;
				}

				for (ApoSubActivityRequest subRequest : activityRequest.subActivities()) {

					CentralApoSubActivityEntity subActivity = new CentralApoSubActivityEntity();

					subActivity.setActivityId(savedActivity.getId());
					subActivity.setSubActivityName(subRequest.subActivityName());
					subActivity.setUnit(subRequest.unit());
					subActivity.setJustification(subRequest.justification());
					subActivity.setDisplayOrder(subRequest.displayOrder());
					subActivity.setCreatedAt(now);
					subActivity.setUpdatedAt(now);

					CentralApoSubActivityEntity savedSubActivity = subActivityRepository.save(subActivity);

					totalSubActivities++;

					// Save sub-activity year-wise targets

					if (subRequest.targets() != null) {

						for (ApoTargetRequest targetRequest : subRequest.targets()) {

							CentralApoYearTargetEntity target = createTarget(savedComponent.getId(),
									savedActivity.getId(), savedSubActivity.getId(), targetRequest, yearIdMap, now);

							targetRepository.save(target);
							totalTargets++;
						}
					}
				}
			}
		}

		return new ApoSaveResponse("Central APO saved successfully", schemeId, years.size(), components.size(),
				totalActivities, totalSubActivities, totalTargets);
	}

	// CREATE TARGET ENTITY
	private CentralApoYearTargetEntity createTarget(Long componentId, Long activityId, Long subActivityId,
			ApoTargetRequest request, Map<Integer, Long> yearIdMap, LocalDateTime now) {

		Long yearId = yearIdMap.get(request.yearNumber());

		if (yearId == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Year not found: " + request.yearNumber());
		}

		CentralApoYearTargetEntity target = new CentralApoYearTargetEntity();

		target.setComponentId(componentId);
		target.setActivityId(activityId);
		target.setSubActivityId(subActivityId);
		target.setYearId(yearId);
		target.setPhysicalTarget(request.physicalTarget());
		target.setFinancialTarget(request.financialTarget());
		target.setCreatedAt(now);
		target.setUpdatedAt(now);

		return target;
	}

	// DELETE EXISTING CENTRAL APO
	private void deleteExistingCentralApo(Long schemeId, Long organizationId) {

		List<CentralApoComponentEntity> components = componentRepository.findBySchemeIdAndOrganizationId(schemeId,
				organizationId);

		List<CentralApoYearEntity> years = yearRepository.findBySchemeIdAndOrganizationIdOrderByYearNumberAsc(schemeId,
				organizationId);

		List<Long> componentIds = components.stream().map(CentralApoComponentEntity::getId).toList();

		List<Long> yearIds = years.stream().map(CentralApoYearEntity::getId).toList();

		if (!componentIds.isEmpty()) {

			// Delete all component and sub-activity targets

			targetRepository.deleteByComponentIdIn(componentIds);

			// Find activities

			List<CentralApoActivityEntity> activities = activityRepository.findByComponentIdIn(componentIds);

			List<Long> activityIds = activities.stream().map(CentralApoActivityEntity::getId).toList();

			if (!activityIds.isEmpty()) {

				// Delete sub-activities

				subActivityRepository.deleteByActivityIdIn(activityIds);

				// Delete activities
				activityRepository.deleteByComponentIdIn(componentIds);
			}

			// Delete components
			componentRepository.deleteBySchemeIdAndOrganizationId(schemeId, organizationId);
		}

		// Delete years

		if (!yearIds.isEmpty()) {
			yearRepository.deleteBySchemeIdAndOrganizationId(schemeId, organizationId);
		}
	}

	// GET CENTRAL APO
	@Override
	@Transactional(readOnly = true)
	public ApoGetResponse getCentralApo(Long schemeId, Long organizationId) {

		// Fetch years by schemeId and organizationId
		List<CentralApoYearEntity> years = yearRepository.findBySchemeIdAndOrganizationIdOrderByYearNumberAsc(schemeId,
				organizationId);

		if (years.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"Central APO data not found for schemeId: " + schemeId + " and organizationId: " + organizationId);
		}

		Map<Long, Integer> yearNumberMap = years.stream()
				.collect(Collectors.toMap(CentralApoYearEntity::getId, CentralApoYearEntity::getYearNumber));

		List<ApoYearResponse> yearResponses = years.stream()
				.map(year -> new ApoYearResponse(year.getId(), year.getYearNumber(), year.getFinancialYear())).toList();

		// Fetch components by schemeId and organizationId
		List<CentralApoComponentEntity> components = componentRepository
				.findBySchemeIdAndOrganizationIdOrderByDisplayOrderAsc(schemeId, organizationId);

		if (components.isEmpty()) {
			return new ApoGetResponse(schemeId, yearResponses, List.of());
		}

		List<Long> componentIds = components.stream().map(CentralApoComponentEntity::getId).toList();

		// Fetch all targets
		List<CentralApoYearTargetEntity> allTargets = targetRepository.findByComponentIdIn(componentIds);

		Map<Long, List<CentralApoYearTargetEntity>> targetsByComponent = allTargets.stream()
				.collect(Collectors.groupingBy(CentralApoYearTargetEntity::getComponentId));

		// Fetch activities
		List<CentralApoActivityEntity> activities = activityRepository.findByComponentIdIn(componentIds);

		Map<Long, List<CentralApoActivityEntity>> activitiesByComponent = activities.stream()
				.collect(Collectors.groupingBy(CentralApoActivityEntity::getComponentId));

		List<Long> activityIds = activities.stream().map(CentralApoActivityEntity::getId).toList();

		// Fetch sub-activities
		List<CentralApoSubActivityEntity> subActivities = activityIds.isEmpty() ? List.of()
				: subActivityRepository.findByActivityIdIn(activityIds);

		Map<Long, List<CentralApoSubActivityEntity>> subActivitiesByActivity = subActivities.stream()
				.collect(Collectors.groupingBy(CentralApoSubActivityEntity::getActivityId));

		// Prepare component responses
		List<ApoComponentResponse> componentResponses = new ArrayList<>();

		for (CentralApoComponentEntity component : components) {

			List<CentralApoYearTargetEntity> componentTargets = targetsByComponent.getOrDefault(component.getId(),
					List.of());

			// Component-level targets only
			List<ApoTargetResponse> targetResponses = componentTargets.stream()
					.filter(target -> target.getSubActivityId() == null)
					.map(target -> toTargetResponse(target, yearNumberMap)).toList();

			// Prepare activity responses
			List<CentralApoActivityEntity> componentActivities = activitiesByComponent.getOrDefault(component.getId(),
					List.of());

			List<ApoActivityResponse> activityResponses = new ArrayList<>();

			for (CentralApoActivityEntity activity : componentActivities) {

				List<CentralApoSubActivityEntity> activitySubs = subActivitiesByActivity.getOrDefault(activity.getId(),
						List.of());

				List<ApoSubActivityResponse> subResponses = new ArrayList<>();

				for (CentralApoSubActivityEntity subActivity : activitySubs) {

					// Sub-activity targets
					List<ApoTargetResponse> subTargets = componentTargets.stream()
							.filter(target -> Objects.equals(target.getSubActivityId(), subActivity.getId()))
							.map(target -> toTargetResponse(target, yearNumberMap)).toList();

					subResponses.add(new ApoSubActivityResponse(subActivity.getId(), subActivity.getSubActivityName(),
							subActivity.getUnit(), subActivity.getJustification(), subActivity.getDisplayOrder(),
							subTargets));
				}

				activityResponses.add(new ApoActivityResponse(activity.getId(), activity.getActivityName(),
						activity.getDisplayOrder(), subResponses));
			}

			componentResponses.add(new ApoComponentResponse(component.getId(), component.getComponentName(),
					component.getUnit(), component.getJustification(), component.getDisplayOrder(), targetResponses,
					activityResponses));
		}

		return new ApoGetResponse(schemeId, yearResponses, componentResponses);
	}

	@Override
	@Transactional
	public CentralApoListingResponse getCentralApoListing(Long schemeId, Long organizationId) {

		SchemeEntity scheme = schemeRepository.findById(schemeId).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme not found with ID: " + schemeId));

		List<CentralApoComponentEntity> components = componentRepository.findBySchemeIdAndOrganizationId(schemeId,
				organizationId);

		List<CentralApoYearEntity> years = yearRepository.findBySchemeIdAndOrganizationIdOrderByYearNumberAsc(schemeId,
				organizationId);

		if (components.isEmpty() || years.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Please save Central APO data before submitting.");
		}

		CentralApoDecisionEntity decision = centralApoDecisionRepository
				.findBySchemeIdAndOrganizationId(schemeId, organizationId).orElseGet(CentralApoDecisionEntity::new);

		decision.setSchemeId(schemeId);
		decision.setOrganizationId(organizationId);
		decision.setIaDecision("SUBMITTED");
		decision.setUpdatedAt(LocalDateTime.now());

		decision = centralApoDecisionRepository.save(decision);

		return new CentralApoListingResponse(schemeId, scheme.getSchemeName(), decision.getIaDecision(),
				decision.getHodDecision(), decision.getPdDecision(), decision.getCampaDecision(),
				decision.getHodRemarks(), decision.getPdRemarks(), decision.getCampaRemarks(), decision.getUpdatedAt());
	}

	@Override
	@Transactional
	public CentralApoListingResponse saveCentralApoDecision(Long schemeId, Long organizationId,
			CentralApoDecisionRequest request) {

		SchemeEntity scheme = schemeRepository.findById(schemeId).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme not found with ID: " + schemeId));

		String roleCode = currentUserService.getLoggedInUserRoleCode();

		CentralApoDecisionEntity centralApoDecisionEntity = centralApoDecisionRepository
				.findBySchemeIdAndOrganizationId(schemeId, organizationId).orElseThrow(
						() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Central APO submission not found."));

		if (!"SUBMITTED".equalsIgnoreCase(centralApoDecisionEntity.getIaDecision())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IA has not submitted Central APO yet.");
		}

		switch (roleCode.toUpperCase()) {

		case "HOD" -> {
			if (request.hodDecision() == null) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "HOD decision is required.");
			}

			centralApoDecisionEntity.setHodDecision(request.hodDecision());
			centralApoDecisionEntity.setHodRemarks(request.hodRemarks());
		}

		case "PD" -> {
			if (request.pdDecision() == null) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "PD decision is required.");
			}

			centralApoDecisionEntity.setPdDecision(request.pdDecision());
			centralApoDecisionEntity.setPdRemarks(request.pdRemarks());
		}

		case "CAMPA", "NATIONAL_CAMPA" -> {
			if (request.campaDecision() == null) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CAMPA decision is required.");
			}

			centralApoDecisionEntity.setCampaDecision(request.campaDecision());
			centralApoDecisionEntity.setCampaRemarks(request.campaRemarks());
		}

		default -> throw new ResponseStatusException(HttpStatus.FORBIDDEN,
				"You are not authorized to give Central APO decision.");
		}

		centralApoDecisionEntity.setUpdatedAt(LocalDateTime.now());

		CentralApoDecisionEntity saved = centralApoDecisionRepository.save(centralApoDecisionEntity);

		return new CentralApoListingResponse(schemeId, scheme.getSchemeName(), saved.getIaDecision(),
				saved.getHodDecision(), saved.getPdDecision(), saved.getCampaDecision(), saved.getHodRemarks(),
				saved.getPdRemarks(), saved.getCampaRemarks(), saved.getUpdatedAt());
	}

	// TARGET RESPONSE MAPPING
	private ApoTargetResponse toTargetResponse(CentralApoYearTargetEntity target, Map<Long, Integer> yearNumberMap) {

		Integer yearNumber = yearNumberMap.get(target.getYearId());

		return new ApoTargetResponse(yearNumber, target.getPhysicalTarget(), target.getFinancialTarget());
	}
}