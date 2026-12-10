package com.campa.mis.repo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.campa.mis.entity.CentralApoYearEntity;

public interface CentralApoYearRepository extends JpaRepository<CentralApoYearEntity, Long> {

	void deleteBySchemeIdAndOrganizationId(Long schemeId, Long organizationId);

	List<CentralApoYearEntity> findBySchemeIdAndOrganizationIdOrderByYearNumberAsc(Long schemeId, Long organizationId);
}