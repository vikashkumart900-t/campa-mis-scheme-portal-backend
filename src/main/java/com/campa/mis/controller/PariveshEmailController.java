package com.campa.mis.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campa.mis.dto.request.PariveshEmailRequest;
import com.campa.mis.service.PariveshEmailService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/mis/parivesh")
@RequiredArgsConstructor
public class PariveshEmailController {

    private final PariveshEmailService pariveshEmailService;

    @PostMapping("/send-email")
    public ResponseEntity<?> sendEmail(
            @Valid @RequestBody PariveshEmailRequest request) {

        String response = pariveshEmailService.sendEmail(request);

        return ResponseEntity.ok(response);
    }
}