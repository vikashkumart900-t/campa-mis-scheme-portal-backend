package com.campa.mis.security;

import java.io.IOException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.campa.mis.repo.UserAccountRepository;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

	private final JwtService jwtService;
	private final UserDetailsService userDetailsService;
	private final UserAccountRepository userAccountRepository;

	public JwtAuthenticationFilter(JwtService jwtService, UserDetailsService userDetailsService,
			UserAccountRepository userAccountRepository) {

		this.jwtService = jwtService;
		this.userDetailsService = userDetailsService;
		this.userAccountRepository = userAccountRepository;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		final String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

		if (authHeader == null || !authHeader.startsWith("Bearer ")) {
			filterChain.doFilter(request, response);
			return;
		}

		final String jwt = authHeader.substring(7);

		try {

			String email = jwtService.extractUsername(jwt);
			String role = jwtService.extractRole(jwt);
			String tokenId = jwtService.extractTokenId(jwt);

			if (email == null || role == null || tokenId == null) {
				unauthorized(response, "INVALID_TOKEN", "Invalid authentication token.");
				return;
			}

			if (SecurityContextHolder.getContext().getAuthentication() == null) {

				// All users authenticate through user_accounts
				UserDetails userDetails = userDetailsService.loadUserByUsername(email);

				// Validate JWT
				if (!jwtService.isTokenValid(jwt, userDetails)) {
					unauthorized(response, "INVALID_TOKEN", "Your authentication token is invalid or expired.");
					return;
				}

				// Validate role against database authorities
				boolean roleMatched = userDetails.getAuthorities().stream().anyMatch(authority -> authority
						.getAuthority().equalsIgnoreCase(role.startsWith("ROLE_") ? role : "ROLE_" + role));

				if (!roleMatched) {
					unauthorized(response, "INVALID_ROLE", "Token role does not match user account role.");
					return;
				}

				// Validate active token ID from user_accounts
				Optional<String> activeToken = userAccountRepository.findActiveTokenIdByEmail(email);

				if (activeToken.isEmpty() || !tokenId.equals(activeToken.get())) {

					unauthorized(response, "SESSION_REPLACED",
							"Your account was logged in from another browser or device.");
					return;
				}

				// Validate database session expiry
				Optional<Instant> sessionExpiry = userAccountRepository.findSessionExpiresAtByEmail(email);

				Instant now = Instant.now();

				if (sessionExpiry.isEmpty()) {
					log.error("Session expiry not found for email: {}", email);
					unauthorized(response, "TOKEN_EXPIRED", "Your session has expired. Please log in again.");
					return;
				}

				Instant expiry = sessionExpiry.get();

				log.info("Email: {}", email);
				log.info("Expiry: {}", expiry);
				log.info("Current time: {}", now);
				log.info("Session valid: {}", expiry.isAfter(now));

				if (!expiry.isAfter(now)) {
					unauthorized(response, "TOKEN_EXPIRED", "Your session has expired. Please log in again.");
					return;
				}

				UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
						userDetails, null, userDetails.getAuthorities());

				authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

				SecurityContextHolder.getContext().setAuthentication(authentication);
			}

			filterChain.doFilter(request, response);

		} catch (io.jsonwebtoken.ExpiredJwtException ex) {

			unauthorized(response, "TOKEN_EXPIRED", "Your session has expired. Please log in again.");

		} catch (io.jsonwebtoken.JwtException | IllegalArgumentException ex) {

			log.error("JWT validation error", ex);

			unauthorized(response, "INVALID_TOKEN", "Invalid authentication token.");

		} catch (Exception ex) {

			log.error("Authentication filter failed for request: {}", request.getRequestURI(), ex);

			unauthorized(response, "AUTHENTICATION_FAILED", "Authentication failed.");
		}
	}

	private void unauthorized(HttpServletResponse response, String code, String message) throws IOException {

		SecurityContextHolder.clearContext();

		response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");

		response.getWriter().write("""
				{
				  "success": false,
				  "code": "%s",
				  "message": "%s"
				}
				""".formatted(code, message));
	}
}