package com.campa.mis.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campa.mis.entity.PariveshUserOfficeEntity;

public interface PariveshUserOfficeRepository extends JpaRepository<PariveshUserOfficeEntity, Long> {

	Optional<PariveshUserOfficeEntity> findByPariveshUserIdAndOfficeIdAndRoleId(Long pariveshUserId, Long officeId,
			Long roleId);

	@Query("""
			    SELECT DISTINCT p.officeName
			    FROM PariveshUserOfficeEntity p
			    WHERE p.officeId = :officeId
			      AND p.isActive = true
			""")
	Optional<String> findDistinctOfficeNameByOfficeId(@Param("officeId") Long officeId);

}