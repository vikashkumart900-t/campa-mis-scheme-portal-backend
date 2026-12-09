package com.campa.mis.repo;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campa.mis.entity.UserSchemeStateFundEntity;

public interface UserSchemeStateFundRepository extends JpaRepository<UserSchemeStateFundEntity, Long> {

	Optional<UserSchemeStateFundEntity> findByUserIdAndSchemeIdAndStateCode(Long userId, Long schemeId,
			String stateCode);

	List<UserSchemeStateFundEntity> findAllBySchemeIdAndIsActiveTrue(Long schemeId);

	List<UserSchemeStateFundEntity> findBySchemeIdAndStateCodeIn(Long schemeId, List<String> stateCodes);

	@Query("""
			    SELECT COALESCE(SUM(u.stateFund), 0)
			    FROM UserSchemeStateFundEntity u
			    WHERE u.schemeId = :schemeId
			      AND u.stateCode = :stateCode
			      AND u.isActive = true
			""")
	BigDecimal getTotalStateFund(@Param("schemeId") Long schemeId, @Param("stateCode") String stateCode);

	Optional<UserSchemeStateFundEntity> findByUserIdAndSchemeIdAndIsActive(Long userId, Long schemeId,
			Boolean isActive);

	Optional<UserSchemeStateFundEntity> findFirstByStateCodeIgnoreCase(String stateCode);

}