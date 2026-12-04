
package com.campa.mis.serviceImpl;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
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
import com.campa.mis.repo.SchemeRepository;
import com.campa.mis.repo.StateRepository;
import com.campa.mis.repo.UserAccountRepository;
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

		// 3. Fetch registered accounts for selected states
		List<UserAccountEntity> accounts = userAccountRepository.findBySchemeIdAndStateCodeIn(request.schemeId(),
				new ArrayList<>(uniqueStateCodes));

		// 4. Create State Code Map
		Map<String, UserAccountEntity> accountMap = accounts.stream()
				.collect(Collectors.toMap(UserAccountEntity::getStateCode, Function.identity()));

		List<StateEmailResult> results = new ArrayList<>();

		int successCount = 0;
		int failedCount = 0;

		// 5. Process each selected state
		for (String stateCode : uniqueStateCodes) {

			// Fetch State Name
			var state = stateRepository.findByStateCode(stateCode).orElse(null);

			String stateName = state != null ? state.getStateName() : null;

			// Find account
			UserAccountEntity account = accountMap.get(stateCode);

			// 6. Account not registered
			if (account == null) {

				results.add(new StateEmailResult(stateCode, stateName, null, "FAILED",
						"State HOD account not registered for this scheme"));

				failedCount++;
				continue;
			}

			// 7. Send email
			try {

				this.stateHodAsyncEmailService.sendStateHodNotification(account, schemeName);

				userAccountRepository.save(account);

				results.add(new StateEmailResult(stateCode, stateName, account.getEmail(), "SENT",
						"Email sent successfully"));

				successCount++;

			} catch (Exception ex) {

				results.add(new StateEmailResult(stateCode, stateName, account.getEmail(), "FAILED",
						"Unable to send email"));

				failedCount++;
			}
		}

		// 8. Final Response
		boolean success = failedCount == 0;

		String message = success ? "All state emails sent successfully"
				: "Email processing completed with some failures";

		return new BulkStateHodEmailResponse(success, message, request.schemeId(), uniqueStateCodes.size(),
				successCount, failedCount, results);
	}

	@Override
	public List<StateHodRegistrationResponse> getStateHodStatus(Long schemeId) {

		String email = currentUserService.getLoggedInUsername();

		return userAccountRepository.findBySchemeIdAndEmailIgnoreCase(schemeId, email).stream()
				.map(account -> new StateHodRegistrationResponse(account.getUserId(), account.getSchemeId(),
						account.getStateCode(), account.getFullName(), account.getEmail(), account.getMobile(),
						account.getDesignation(), "ACTIVE".equalsIgnoreCase(account.getAccountStatus()),
						"ACTIVE".equalsIgnoreCase(account.getAccountStatus()) ? "Approved" : "Pending"))
				.toList();
	}

}
