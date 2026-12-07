package com.campa.mis.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.campa.mis.entity.ApoCwlwDecisionEntity;

public interface ApoCwlwDecisionRepository extends JpaRepository<ApoCwlwDecisionEntity, Long> {

	Optional<ApoCwlwDecisionEntity> findBySchemeIdAndOfficeId(Long schemeId, Long officeId);
}