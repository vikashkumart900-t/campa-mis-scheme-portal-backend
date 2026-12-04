package com.campa.mis.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.campa.mis.entity.ApoComponentEntity;

public interface ApoComponentRepository extends JpaRepository<ApoComponentEntity, Long> {

	List<ApoComponentEntity> findBySchemeId(Long schemeId);

	void deleteBySchemeId(Long schemeId);

	List<ApoComponentEntity> findBySchemeIdAndOfficeIdOrderByDisplayOrderAsc(Long schemeId,Long officeId);

	List<ApoComponentEntity> findBySchemeIdAndOfficeId(Long schemeId, Long officeId);

}