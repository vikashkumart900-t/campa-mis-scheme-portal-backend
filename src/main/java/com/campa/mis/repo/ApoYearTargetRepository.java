package com.campa.mis.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.campa.mis.entity.ApoYearTargetEntity;

public interface ApoYearTargetRepository extends JpaRepository<ApoYearTargetEntity, Long> {

	List<ApoYearTargetEntity> findByYearIdIn(List<Long> yearIds);
}