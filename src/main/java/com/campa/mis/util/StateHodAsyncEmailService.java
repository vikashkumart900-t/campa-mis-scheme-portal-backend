package com.campa.mis.util;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.campa.mis.entity.StateHodAccountEntity;
import com.campa.mis.service.PariveshEmailService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class StateHodAsyncEmailService {

	private final PariveshEmailService pariveshEmailService;

	@Async("stateHodEmailExecutor")
	public void sendRegistrationEmail(String email, String fullName, String password) {

		try {
			pariveshEmailService.sendStateHodRegistrationEmail(email, fullName, password);
		} catch (Exception ex) {
			// Log the exception
			System.err.println("State HOD email failed: " + ex.getMessage());
		}
	}
	
	@Async("stateHodEmailNotifyExecutor")
	public void sendStateHodNotification(StateHodAccountEntity account, String schemeName) {
		try {
			pariveshEmailService.sendStateHodNotification(account, schemeName);
		} catch (Exception ex) {
			// Log the exception
			System.err.println("State HOD notification email failed: " + ex.getMessage());
		}
	}
}