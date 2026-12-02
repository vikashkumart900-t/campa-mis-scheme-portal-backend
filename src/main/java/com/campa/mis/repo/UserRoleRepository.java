package com.campa.mis.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campa.mis.entity.UserRoleEntity;

public interface UserRoleRepository extends JpaRepository<UserRoleEntity, Long> {

	Optional<UserRoleEntity> findByRoleCodeAndIsActiveTrue(String roleCode);

	Optional<UserRoleEntity> findByRoleCode(String roleCode);

	@Query(value = """
			SELECT role_id
			FROM mis_scheme.user_roles
			WHERE UPPER(role_code) = UPPER(:roleCode)
			  AND is_active = true
			""", nativeQuery = true)
	Optional<Long> findRoleIdByRoleCode(@Param("roleCode") String roleCode);
}