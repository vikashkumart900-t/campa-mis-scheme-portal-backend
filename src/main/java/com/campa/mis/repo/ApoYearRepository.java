package com.campa.mis.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.campa.mis.entity.ApoYearEntity;

public interface ApoYearRepository extends JpaRepository<ApoYearEntity, Long> {

	void deleteBySchemeIdAndOfficeId(Long schemeId, Long officeId);

	List<ApoYearEntity> findBySchemeIdAndOfficeIdOrderByYearNumber(Long schemeId, Long officeId);

}