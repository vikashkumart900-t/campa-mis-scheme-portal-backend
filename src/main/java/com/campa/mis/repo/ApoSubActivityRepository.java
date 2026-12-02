package com.campa.mis.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.campa.mis.entity.ApoSubActivityEntity;

public interface ApoSubActivityRepository extends JpaRepository<ApoSubActivityEntity, Long> {

	List<ApoSubActivityEntity> findByActivityId(Long activityId);

	List<ApoSubActivityEntity> findByActivityIdInOrderByDisplayOrderAsc(List<Long> activityIds);
}