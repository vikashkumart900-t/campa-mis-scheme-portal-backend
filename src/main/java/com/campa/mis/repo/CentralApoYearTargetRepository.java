package com.campa.mis.repo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.campa.mis.entity.CentralApoYearTargetEntity;

public interface CentralApoYearTargetRepository extends JpaRepository<CentralApoYearTargetEntity, Long> {

	List<CentralApoYearTargetEntity> findByYearId(Long yearId);

	List<CentralApoYearTargetEntity> findByYearIdIn(List<Long> yearIds);

	void deleteByYearIdIn(List<Long> yearIds);

	void deleteByComponentIdIn(List<Long> componentIds);

	List<CentralApoYearTargetEntity> findByComponentIdIn(List<Long> componentIds);

}