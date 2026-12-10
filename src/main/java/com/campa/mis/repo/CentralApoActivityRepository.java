package com.campa.mis.repo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.campa.mis.entity.CentralApoActivityEntity;

public interface CentralApoActivityRepository extends JpaRepository<CentralApoActivityEntity, Long> {

	List<CentralApoActivityEntity> findByComponentIdOrderByDisplayOrderAsc(Long componentId);

	List<CentralApoActivityEntity> findByComponentIdIn(List<Long> componentIds);

	void deleteByComponentIdIn(List<Long> componentIds);
}