package com.campa.mis.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.campa.mis.entity.ApoCwlwDecisionEntity;

public interface ApoCwlwDecisionRepository extends JpaRepository<ApoCwlwDecisionEntity, Long> {

	Optional<ApoCwlwDecisionEntity> findBySchemeIdAndOfficeId(Long schemeId, Long officeId);

	List<ApoCwlwDecisionEntity> findBySchemeIdAndStateCodeIn(Long schemeId, List<String> stateCodes);

	ApoCwlwDecisionEntity findBySchemeIdAndStateCodeAndOfficeId(Long schemeId, String stateCode, Long officeId);

	List<ApoCwlwDecisionEntity> findAllBySchemeIdAndStateCode(Long schemeId, String stateCode);

}