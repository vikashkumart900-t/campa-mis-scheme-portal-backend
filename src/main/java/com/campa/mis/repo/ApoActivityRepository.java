package com.campa.mis.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.campa.mis.entity.ApoActivityEntity;

public interface ApoActivityRepository extends JpaRepository<ApoActivityEntity, Long> {

	List<ApoActivityEntity> findByComponentId(Long componentId);

	List<ApoActivityEntity> findByComponentIdInOrderByDisplayOrderAsc(List<Long> componentIds);
}