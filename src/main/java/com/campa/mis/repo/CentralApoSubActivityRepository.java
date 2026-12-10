package com.campa.mis.repo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.campa.mis.entity.CentralApoSubActivityEntity;

public interface CentralApoSubActivityRepository extends JpaRepository<CentralApoSubActivityEntity, Long> {

	List<CentralApoSubActivityEntity> findByActivityIdOrderByDisplayOrderAsc(Long activityId);

	List<CentralApoSubActivityEntity> findByActivityIdIn(List<Long> activityIds);

	void deleteByActivityIdIn(List<Long> activityIds);
}