package com.campa.mis.repo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.campa.mis.entity.CentralApoComponentEntity;

public interface CentralApoComponentRepository extends JpaRepository<CentralApoComponentEntity, Long> {

	List<CentralApoComponentEntity> findBySchemeIdAndOrganizationId(Long schemeId, Long organizationId);

	void deleteBySchemeIdAndOrganizationId(Long schemeId, Long organizationId);

	List<CentralApoComponentEntity> findBySchemeIdAndOrganizationIdOrderByDisplayOrderAsc(Long schemeId,
			Long organizationId);

}