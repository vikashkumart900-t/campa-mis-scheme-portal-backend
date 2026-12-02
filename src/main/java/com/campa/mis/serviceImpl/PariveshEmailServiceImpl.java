package com.campa.mis.serviceImpl;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.campa.mis.dto.request.PariveshEmailRequest;
import com.campa.mis.entity.StateHodAccountEntity;
import com.campa.mis.service.PariveshEmailService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PariveshEmailServiceImpl implements PariveshEmailService {

	private final RestTemplate restTemplate;

	@Value("${parivesh.email.url}")
	private String pariveshEmailUrl;

	@Override
	public String sendEmail(PariveshEmailRequest request) {

		Map<String, Object> payload = Map.of("to", request.to(), "subject", request.subject(), "vmname",
				"simple_email_content.vm", "body", Map.of("simple_content", request.simpleContent()));

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		headers.setAccept(List.of(MediaType.ALL));

		HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);

		ResponseEntity<String> response = restTemplate.exchange(pariveshEmailUrl, HttpMethod.POST, entity,
				String.class);

		return response.getBody();
	}

	@Override
	public void sendOtpEmail(String toEmail, String otp) {

		String subject = "CAMPA SCHEME-MIS Portal - Password Reset OTP";

		String content = """
				<html>
				<body>
				    <p>Dear User,</p>

				    <p>We received a request to reset your CAMPA MIS Portal password.</p>

				    <h2>Your One-Time Password (OTP) is: %s</h2>

				    <p>This OTP is valid for 5 minutes.</p>

				    <p>Please do not share this OTP with anyone.</p>

				    <p>If you did not request a password reset, please ignore this email.</p>

				    <p>Regards,<br/>
				    CAMPA MIS Portal Team</p>
				</body>
				</html>
				""".formatted(otp);

		PariveshEmailRequest request = new PariveshEmailRequest(toEmail, subject, content);

		sendEmail(request);
	}

	@Override
	public void sendRegistrationEmail(String toEmail, String username, String password) {

		String subject = "CAMPA SCHEME-MIS Portal - Registration Request Received";

		String content = """
				<html>
				<body>
				    <p>Dear User,</p>

				    <p>We received a request for registration on CAMPA MIS Portal.</p>

				    <p>Your login credentials are as follows:</p>

				    <p>
				        <b>Username:</b> %s<br/>
				        <b>Password:</b> %s
				    </p>

				    <p>
				        Your account is currently pending approval by CAMPA.
				        You will be able to log in to the portal only after
				        your registration has been approved by CAMPA.
				    </p>

				    <p>Please change your password after your first login.</p>

				    <p>
				        If you did not request a registration, please ignore this email.
				    </p>

				    <p>
				        Regards,<br/>
				        CAMPA MIS Portal Team
				    </p>
				</body>
				</html>
				""".formatted(username, password);

		PariveshEmailRequest request = new PariveshEmailRequest(toEmail, subject, content);

		sendEmail(request);
	}

	@Override
	public void sendStateHodRegistrationEmail(String to, String name, String password) {

		String subject = "CAMPA MIS Portal - STATE HOD Registration Successful";

		String content = """
				<html>
				<body>
				    <p>Dear %s,</p>

				    <p>
				        Your STATE HOD account has been successfully registered
				        on the CAMPA MIS Portal.
				    </p>

				    <p>Your login credentials are as follows:</p>

				    <p>
				        <b>Username:</b> %s<br/>
				        <b>Password:</b> %s
				    </p>

				    <p>
				        Your account is now ACTIVE. You can log in to the portal
				        using your registered email address and password.
				    </p>

				    <p>
				        You are now eligible to submit the Annual Plan of Operation (APO)
				        through the CAMPA MIS Portal.
				    </p>

				    <p>
				        Regards,<br/>
				        CAMPA MIS Portal Team
				    </p>
				</body>
				</html>
				""".formatted(name, to, password);

		PariveshEmailRequest request = new PariveshEmailRequest(to, subject, content);

		sendEmail(request);
	}

	@Override
	public void sendStateHodNotification(StateHodAccountEntity account, String schemeName) {

		String subject = "CAMPA MIS - Scheme Notification";

		String content = """
				<html>
				<body>
				    <p>Dear %s,</p>

				    <p>
				        Your STATE HOD account has been successfully registered
				        on the CAMPA MIS Portal.
				    </p>

				    <p>Your login credentials are as follows:</p>

				    <p>
				        <b>Username:</b> %s
				    </p>

				    <p>
				        Your account is now ACTIVE. You can log in to the portal
				        using your registered email address and password.
				    </p>

				    <p>
				        You are now eligible to submit the Annual Plan of Operation (APO)
				        through the CAMPA MIS Portal.
				    </p>

				    <p><b>Scheme Name:</b> %s</p>

				    <p>
				        For security reasons, please change your password
				        after your first login.
				    </p>

				    <p>
				        Regards,<br/>
				        CAMPA MIS Portal Team
				    </p>
				</body>
				</html>
				""".formatted(account.getName(), account.getEmail(), schemeName);

		PariveshEmailRequest request = new PariveshEmailRequest(account.getEmail(), subject, content);

		sendEmail(request);
	}

	@Override
	public void sendLoginAprroval(String username) {

		String subject = "CAMPA SCHEME-MIS Portal - Login Approval From CAMPA";

		String content = """
				<html>
				<body>
				    <p>Dear User,</p>

				    <p>
				        Your CAMPA Scheme-MIS Portal login account
				        has been approved successfully.
				    </p>

				    <p>You can now log in to the portal using the following credentials:</p>

				    <p>
				        <b>Username:</b> %s
				    </p>

				    <p>
				        Regards,<br/>
				        CAMPA MIS Portal Team
				    </p>
				</body>
				</html>
				""".formatted(username);

		PariveshEmailRequest request = new PariveshEmailRequest(username, subject, content);

		sendEmail(request);
	}
}