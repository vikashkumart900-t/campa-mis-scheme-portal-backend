package com.campa.mis.repo;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campa.mis.dto.response.UserAccountProjection;
import com.campa.mis.entity.UserAccountEntity;

import jakarta.transaction.Transactional;

public interface UserAccountRepository extends JpaRepository<UserAccountEntity, Long> {

	Optional<UserAccountEntity> findByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCase(String email);

	@Query(value = """
			SELECT
			    ua.user_id AS "userId",
			    ua.email AS "email",
			    ua.password_hash AS "passwordHash",
			    ua.account_status AS "accountStatus",
			    ur.role_code AS "roleCode",
			    ua.active_token_id AS "activeTokenId",
			    ua.session_expires_at AS "sessionExpiresAt"
			FROM mis_scheme.user_accounts ua
			JOIN mis_scheme.user_roles ur
			    ON ua.role_id = ur.role_id
			WHERE LOWER(ua.email) = LOWER(:email)
			  AND ur.is_active = true
			""", nativeQuery = true)
	Optional<UserAccountProjection> findUserForAuthentication(@Param("email") String email);

	@Modifying
	@Query(value = """
			UPDATE mis_scheme.user_accounts
			SET
			    active_token_id = :tokenId,
			    session_expires_at = :expiresAt,
			    last_login_at = :lastLoginAt
			WHERE user_id = :userId
			""", nativeQuery = true)
	int acquireSession(@Param("userId") Long userId, @Param("tokenId") String tokenId,
			@Param("expiresAt") OffsetDateTime expiresAt, @Param("lastLoginAt") OffsetDateTime lastLoginAt);

	@Query(value = """
			SELECT active_token_id
			FROM mis_scheme.user_accounts
			WHERE LOWER(email) = LOWER(:email)
			""", nativeQuery = true)
	Optional<String> findActiveTokenIdByEmail(@Param("email") String email);

	@Modifying
	@Transactional
	@Query(value = """
			UPDATE mis_scheme.user_accounts
			SET active_token_id = :tokenId,
			    session_expires_at = :expiresAt,
			    last_login_at = CURRENT_TIMESTAMP
			WHERE user_id = :userId
			""", nativeQuery = true)
	int updateActiveSession(@Param("userId") Long userId, @Param("tokenId") String tokenId,
			@Param("expiresAt") OffsetDateTime expiresAt);

	@Modifying
	@Transactional
	@Query(value = """
			UPDATE mis_scheme.user_accounts
			SET active_token_id = NULL,
			    session_expires_at = NULL
			WHERE user_id = :userId
			AND active_token_id = :tokenId
			""", nativeQuery = true)
	int clearActiveSession(@Param("userId") Long userId, @Param("tokenId") String tokenId);

	@Query(value = "select ua.full_name,ua.email,ua.account_status from mis_scheme.user_roles ur left join mis_scheme.user_accounts ua \r\n"
			+ "ON ua.role_id = ur.role_id where ur.role_code=:roleCode", nativeQuery = true)

	List<Object[]> getRoleStatusByRoleCode(@Param("roleCode") String roleCode);

	@Query("""
			    SELECT u.officeId
			    FROM UserAccountEntity u
			    WHERE LOWER(u.email) = LOWER(:email)
			""")
	Optional<Long> findOfficeIdByEmail(String email);

	@Query(value = """
			SELECT session_expires_at
			FROM mis_scheme.user_accounts
			WHERE LOWER(email) = LOWER(:email)
			""", nativeQuery = true)
	Optional<Instant> findSessionExpiresAtByEmail(@Param("email") String email);

	boolean existsBySchemeIdAndStateCode(Long schemeId, String stateCode);

	List<UserAccountEntity> findBySchemeIdAndStateCodeIn(Long schemeId, List<String> stateCodes);

	List<UserAccountEntity> findBySchemeIdAndStateCode(Long schemeId, String stateCode);

	@Query(value = """
			SELECT ua.*
			FROM mis_scheme.user_accounts ua
			JOIN mis_scheme.user_roles ur
			    ON ua.role_id = ur.role_id
			WHERE ua.scheme_id = :schemeId
			  AND ur.role_code = 'STATE_HOD'
			""", nativeQuery = true)
	List<UserAccountEntity> findStateHodAccountsBySchemeId(@Param("schemeId") Long schemeId);

	List<UserAccountEntity> findBySchemeIdAndEmailIgnoreCase(Long schemeId, String email);
}