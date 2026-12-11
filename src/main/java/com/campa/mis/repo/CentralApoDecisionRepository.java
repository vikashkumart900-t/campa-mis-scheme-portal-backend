package com.campa.mis.repo;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.campa.mis.entity.CentralApoDecisionEntity;

public interface CentralApoDecisionRepository extends JpaRepository<CentralApoDecisionEntity, Long> {

	Optional<CentralApoDecisionEntity> findBySchemeIdAndOrganizationId(Long schemeId, Long organizationId);

	List<CentralApoDecisionEntity> findByOrganizationId(Long organizationId);
}