
package com.campa.mis.serviceImpl;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.campa.mis.dto.request.BulkStateHodEmailRequest;
import com.campa.mis.dto.response.BulkStateHodEmailResponse;
import com.campa.mis.dto.response.BulkStateHodEmailResponse.StateEmailResult;
import com.campa.mis.dto.response.StateHodRegistrationResponse;
import com.campa.mis.entity.UserAccountEntity;
import com.campa.mis.entity.UserSchemeStateFundEntity;
import com.campa.mis.repo.SchemeRepository;
import com.campa.mis.repo.StateRepository;
import com.campa.mis.repo.UserAccountRepository;
import com.campa.mis.repo.UserSchemeStateFundRepository;
import com.campa.mis.security.JwtService;
import com.campa.mis.service.CurrentUserService;
import com.campa.mis.service.StateHodAccountService;
import com.campa.mis.util.StateHodAsyncEmailService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class StateHodAccountServiceImpl implements StateHodAccountService {

	private final UserAccountRepository userAccountRepository;
	private final SchemeRepository schemeRepository;
	private final StateRepository stateRepository;
	private final PasswordEncoder passwordEncoder;
	private final PariveshEmailServiceImpl pariveshEmailService;
	private final StateHodAsyncEmailService stateHodAsyncEmailService;
	private final JwtService jwtService;
	@Value("${jwt.expiration-ms}")
	private long expirationTime;
	private final CurrentUserService currentUserService;
	private final UserSchemeStateFundRepository userSchemeStateFundRepository;

	// BULK SEND EMAIL TO SELECTED STATES

	@Override
	@Transactional
	public BulkStateHodEmailResponse bulkSendEmail(BulkStateHodEmailRequest request) {

		// 1. Validate Scheme
		var scheme = schemeRepository.findById(request.schemeId())
				.orElseThrow(() -> new IllegalArgumentException("Scheme not found"));

		String schemeName = scheme.getSchemeName();

		// 2. Remove blank and duplicate state codes
		Set<String> uniqueStateCodes = request.stateCodes().stream().filter(code -> code != null && !code.isBlank())
				.map(String::trim).collect(Collectors.toCollection(LinkedHashSet::new));

		if (uniqueStateCodes.isEmpty()) {
			throw new IllegalArgumentException("Please select at least one valid state");
		}

		// 3. Fetch scheme-wise state fund records
		List<UserSchemeStateFundEntity> stateFundRecords = userSchemeStateFundRepository
				.findBySchemeIdAndStateCodeIn(request.schemeId(), new ArrayList<>(uniqueStateCodes));

		// 4. Group records by state code
		Map<String, List<UserSchemeStateFundEntity>> stateFundMap = stateFundRecords.stream()
				.collect(Collectors.groupingBy(UserSchemeStateFundEntity::getStateCode));

		// 5. Fetch corresponding user accounts
		List<Long> userIds = stateFundRecords.stream().map(UserSchemeStateFundEntity::getUserId).distinct().toList();

		Map<Long, UserAccountEntity> userMap = userAccountRepository.findByUserIdIn(userIds).stream()
				.collect(Collectors.toMap(UserAccountEntity::getUserId, Function.identity()));

		List<StateEmailResult> results = new ArrayList<>();

		int successCount = 0;
		int failedCount = 0;

		// 6. Process each selected state
		for (String stateCode : uniqueStateCodes) {

			var state = stateRepository.findByStateCode(stateCode).orElse(null);

			String stateName = state != null ? state.getStateName() : null;

			List<UserSchemeStateFundEntity> allocations = stateFundMap.get(stateCode);

			// 7. Account not registered
			if (allocations == null || allocations.isEmpty()) {

				results.add(new StateEmailResult(stateCode, stateName, null, "FAILED",
						"State HOD account not registered for this scheme"));

				failedCount++;
				continue;
			}

			// 8. Multiple accounts for same state
			if (allocations.size() > 1) {

				results.add(new StateEmailResult(stateCode, stateName, null, "FAILED",
						"Multiple user allocations found for this state"));

				failedCount++;
				continue;
			}

			// 9. Get User Account using Foreign Key
			Long userId = allocations.get(0).getUserId();

			UserAccountEntity account = userMap.get(userId);

			if (account == null) {

				results.add(new StateEmailResult(stateCode, stateName, null, "FAILED", "User account not found"));

				failedCount++;
				continue;
			}

			// 10. Send Email
			try {

				this.stateHodAsyncEmailService.sendStateHodNotification(account, schemeName);

				results.add(new StateEmailResult(stateCode, stateName, account.getEmail(), "SENT",
						"Email notification initiated successfully"));

				successCount++;

			} catch (Exception ex) {

				results.add(new StateEmailResult(stateCode, stateName, account.getEmail(), "FAILED",
						"Unable to send email"));

				failedCount++;
			}
		}

		// 11. Final Response
		boolean success = failedCount == 0;

		String message = success ? "All state emails sent successfully"
				: "Email processing completed with some failures";

		return new BulkStateHodEmailResponse(success, message, request.schemeId(), uniqueStateCodes.size(),
				successCount, failedCount, results);
	}

	@Override
	public List<StateHodRegistrationResponse> getStateHodStatus(Long schemeId) {

		String email = currentUserService.getLoggedInUsername();

		Optional<UserAccountEntity> accounts = userAccountRepository.findByEmailIgnoreCase(email);

		return accounts.stream().map(account -> {

			UserSchemeStateFundEntity stateFund = userSchemeStateFundRepository
					.findByUserIdAndSchemeIdAndIsActive(account.getUserId(), schemeId, false).orElse(null);

			return new StateHodRegistrationResponse(account.getUserId(), schemeId,
					stateFund != null ? stateFund.getStateCode() : null, account.getFullName(), account.getEmail(),
					account.getMobile(), account.getDesignation(),
					"ACTIVE".equalsIgnoreCase(account.getAccountStatus()),
					"ACTIVE".equalsIgnoreCase(account.getAccountStatus()) ? "Approved" : "Pending");
		}).toList();
	}

}
