
package com.campa.mis.serviceImpl;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.campa.mis.dto.request.*;
import com.campa.mis.dto.response.ApoActivityResponse;
import com.campa.mis.dto.response.ApoComponentResponse;
import com.campa.mis.dto.response.ApoGetResponse;
import com.campa.mis.dto.response.ApoSaveResponse;
import com.campa.mis.dto.response.ApoSubActivityResponse;
import com.campa.mis.dto.response.ApoTargetResponse;
import com.campa.mis.dto.response.ApoYearResponse;
import com.campa.mis.entity.*;
import com.campa.mis.repo.*;
import com.campa.mis.service.ApoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ApoServiceImpl implements ApoService {

	private final ApoComponentRepository componentRepository;
	private final ApoActivityRepository activityRepository;
	private final ApoSubActivityRepository subActivityRepository;
	private final ApoYearRepository yearRepository;
	private final ApoYearTargetRepository targetRepository;

	// SAVE / UPDATE APO
	@Override
	@Transactional
	public ApoSaveResponse saveApo(Long schemeId, ApoSaveRequest request) {

		// STEP 1: Validate years

		Map<Integer, String> yearLabels = new HashMap<>();

		for (ApoYearRequest year : request.years()) {

			if (yearLabels.putIfAbsent(year.yearNumber(), year.yearLabel()) != null) {

				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"Duplicate year number: " + year.yearNumber());
			}
		}

		// STEP 2: Delete old APO years and their targets

		yearRepository.deleteBySchemeId(schemeId);
		yearRepository.flush();

		// STEP 3: Delete old components.
		// Database ON DELETE CASCADE removes their activities,
		// sub-activities and associated targets.

		componentRepository.deleteBySchemeId(schemeId);
		componentRepository.flush();

		// STEP 4: Save years

		Map<Integer, Long> yearIdMap = new HashMap<>();

		for (ApoYearRequest yearRequest : request.years()) {

			ApoYearEntity yearEntity = new ApoYearEntity();

			yearEntity.setSchemeId(schemeId);
			yearEntity.setYearNumber(yearRequest.yearNumber());
			yearEntity.setYearLabel(yearRequest.yearLabel());

			ApoYearEntity savedYear = yearRepository.save(yearEntity);

			yearIdMap.put(savedYear.getYearNumber(), savedYear.getId());
		}

		// STEP 5: Save components, activities and sub-activities

		int totalComponents = 0;
		int totalActivities = 0;
		int totalSubActivities = 0;
		int totalTargets = 0;

		for (ApoComponentRequest componentRequest : request.components()) {

			// SAVE COMPONENT
			ApoComponentEntity component = new ApoComponentEntity();

			component.setSchemeId(schemeId);
			component.setComponentName(componentRequest.componentName());
			component.setUnit(componentRequest.unit());
			component.setJustification(componentRequest.justification());
			component.setDisplayOrder(orderOrDefault(componentRequest.displayOrder()));

			ApoComponentEntity savedComponent = componentRepository.save(component);

			totalComponents++;

			// COMPONENT YEAR-WISE TARGETS

			List<ApoTargetRequest> componentTargets = componentRequest.targets() == null ? List.of()
					: componentRequest.targets();

			totalTargets += saveTargets(componentTargets, savedComponent.getId(), null, yearIdMap);

			// SAVE ACTIVITIES

			List<ApoActivityRequest> activities = componentRequest.activities() == null ? List.of()
					: componentRequest.activities();

			for (ApoActivityRequest activityRequest : activities) {

				ApoActivityEntity activity = new ApoActivityEntity();

				activity.setComponentId(savedComponent.getId());

				activity.setActivityName(activityRequest.activityName());

				activity.setDisplayOrder(orderOrDefault(activityRequest.displayOrder()));

				ApoActivityEntity savedActivity = activityRepository.save(activity);

				totalActivities++;

				// SAVE SUB-ACTIVITIES
				List<ApoSubActivityRequest> subActivities = activityRequest.subActivities() == null ? List.of()
						: activityRequest.subActivities();

				for (ApoSubActivityRequest subRequest : subActivities) {

					ApoSubActivityEntity subActivity = new ApoSubActivityEntity();

					subActivity.setActivityId(savedActivity.getId());

					subActivity.setSubActivityName(subRequest.subActivityName());

					subActivity.setUnit(subRequest.unit());

					subActivity.setJustification(subRequest.justification());

					subActivity.setDisplayOrder(orderOrDefault(subRequest.displayOrder()));

					ApoSubActivityEntity savedSubActivity = subActivityRepository.save(subActivity);

					totalSubActivities++;

					// SUB-ACTIVITY YEAR-WISE TARGETS
					List<ApoTargetRequest> subTargets = subRequest.targets() == null ? List.of() : subRequest.targets();

					totalTargets += saveTargets(subTargets, null, savedSubActivity.getId(), yearIdMap);
				}
			}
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

	// DELETE APO
	@Override
	@Transactional
	public void deleteApo(Long schemeId) {

		yearRepository.deleteBySchemeId(schemeId);
		componentRepository.deleteBySchemeId(schemeId);
	}

	@Override
	@Transactional(readOnly = true)
	public ApoGetResponse getApo(Long schemeId) {

		// 1. Get years
		List<ApoYearEntity> years = this.yearRepository.findBySchemeIdOrderByYearNumber(schemeId);

		// 2. Get components
		List<ApoComponentEntity> components = this.componentRepository.findBySchemeIdOrderByDisplayOrderAsc(schemeId);

		if (years.isEmpty() && components.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "APO data not found for schemeId: " + schemeId);
		}

		// 3. Create year ID -> year number mapping
		Map<Long, Integer> yearNumberMap = years.stream()
				.collect(Collectors.toMap(ApoYearEntity::getId, ApoYearEntity::getYearNumber));

		// 4. Get all targets for this scheme's years
		List<Long> yearIds = years.stream().map(ApoYearEntity::getId).toList();

		List<ApoYearTargetEntity> targets = yearIds.isEmpty() ? List.of() : targetRepository.findByYearIdIn(yearIds);

		// 5. Group component-level targets by component ID
		Map<Long, List<ApoYearTargetEntity>> componentTargetMap = targets.stream()
				.filter(t -> t.getComponentId() != null)
				.collect(Collectors.groupingBy(ApoYearTargetEntity::getComponentId));

		// 6. Group sub-activity targets by sub-activity ID
		Map<Long, List<ApoYearTargetEntity>> subActivityTargetMap = targets.stream()
				.filter(t -> t.getSubActivityId() != null)
				.collect(Collectors.groupingBy(ApoYearTargetEntity::getSubActivityId));

		// 7. Get all activities for components
		List<Long> componentIds = components.stream().map(ApoComponentEntity::getId).toList();

		List<ApoActivityEntity> activities = componentIds.isEmpty() ? List.of()
				: activityRepository.findByComponentIdInOrderByDisplayOrderAsc(componentIds);

		// 8. Group activities by component ID
		Map<Long, List<ApoActivityEntity>> activityMap = activities.stream()
				.collect(Collectors.groupingBy(ApoActivityEntity::getComponentId));

		// 9. Get all sub-activities for activities
		List<Long> activityIds = activities.stream().map(ApoActivityEntity::getId).toList();

		List<ApoSubActivityEntity> subActivities = activityIds.isEmpty() ? List.of()
				: subActivityRepository.findByActivityIdInOrderByDisplayOrderAsc(activityIds);

		// 10. Group sub-activities by activity ID
		Map<Long, List<ApoSubActivityEntity>> subActivityMap = subActivities.stream()
				.collect(Collectors.groupingBy(ApoSubActivityEntity::getActivityId));

		// 11. Build nested response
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

		// 12. Map years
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

}
