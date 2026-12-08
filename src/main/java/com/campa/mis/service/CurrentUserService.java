package com.campa.mis.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.campa.mis.entity.UserAccountEntity;
import com.campa.mis.repo.UserAccountRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

	private final UserAccountRepository userAccountRepository;

	public Long[] getLoggedInUserOfficeId() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

		if (authentication == null || !authentication.isAuthenticated()) {
			throw new AccessDeniedException("User not authenticated");
		}

		String username = authentication.getName();
		List<Long> officeIds = userAccountRepository.findOfficeIdsByEmail(username);

		if (officeIds == null || officeIds.isEmpty()) {
			throw new AccessDeniedException("Office ID not found");
		}

		return officeIds.toArray(Long[]::new);
	}

	public String getLoggedInUsername() {

		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

		if (authentication == null || !authentication.isAuthenticated()
				|| authentication instanceof AnonymousAuthenticationToken) {
			throw new AccessDeniedException("User not authenticated");
		}

		return authentication.getName();
	}

	public UserAccountEntity getLoggedInUserAccount() {

		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

		if (authentication == null || !authentication.isAuthenticated()
				|| authentication instanceof AnonymousAuthenticationToken) {
			throw new AccessDeniedException("User not authenticated");
		}

		String username = authentication.getName();

		return userAccountRepository.findByEmailIgnoreCase(username)
				.orElseThrow(() -> new AccessDeniedException("User account not found"));
	}

	public String getLoggedInUserRoleCode() {

		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

		if (authentication == null || !authentication.isAuthenticated()
				|| authentication instanceof AnonymousAuthenticationToken) {

			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not authenticated");
		}

		return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
				.filter(role -> role.startsWith("ROLE_")).map(role -> role.substring(5)).findFirst()
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Role code not found"));
	}
}