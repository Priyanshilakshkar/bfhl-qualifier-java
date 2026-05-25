package com.bfhl.solution.service;

import com.bfhl.solution.model.GenerateWebhookRequest;
import com.bfhl.solution.model.GenerateWebhookResponse;
import com.bfhl.solution.model.SubmitQueryRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class BfhlService {

    private static final Logger log = LoggerFactory.getLogger(BfhlService.class);

    private final RestTemplate restTemplate;

    @Value("${bfhl.student.name}")
    private String studentName;

    @Value("${bfhl.student.regNo}")
    private String studentRegNo;

    @Value("${bfhl.student.email}")
    private String studentEmail;

    @Value("${bfhl.api.generate-webhook-url}")
    private String generateWebhookUrl;

    @Value("${bfhl.api.retry.max-attempts:3}")
    private int maxRetryAttempts;

    @Value("${bfhl.api.retry.backoff-ms:1000}")
    private long retryBackoffMs;

    @Value("${bfhl.sql.query}")
    private String finalSqlQuery;

    public BfhlService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        log.info("Application ready event received. Initiating BFHL automated pipeline...");
        try {
            executePipeline();
        } catch (Exception e) {
            log.error("Automated pipeline failed with exception: ", e);
        }
    }

    public void executePipeline() throws Exception {
        log.info("Step 1: Generating Webhook for candidate: {} ({})", studentName, studentRegNo);
        GenerateWebhookResponse webhookResponse = generateWebhookWithRetry();
        if (webhookResponse == null || webhookResponse.getWebhook() == null || webhookResponse.getAccessToken() == null) {
            throw new IllegalStateException("Failed to generate webhook response containing valid webhook URL and access token");
        }

        String webhookUrl = webhookResponse.getWebhook();
        String accessToken = webhookResponse.getAccessToken();
        log.info("Webhook successfully generated. Destination: {}", webhookUrl);

        log.info("Step 2: Submitting SQL solution to webhook...");
        submitSolutionWithRetry(webhookUrl, accessToken);
    }

    private GenerateWebhookResponse generateWebhookWithRetry() throws InterruptedException {
        GenerateWebhookRequest requestPayload = GenerateWebhookRequest.builder()
                .name(studentName)
                .regNo(studentRegNo)
                .email(studentEmail)
                .build();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<GenerateWebhookRequest> entity = new HttpEntity<>(requestPayload, headers);
        int attempts = 0;

        while (attempts < maxRetryAttempts) {
            attempts++;
            log.info("Sending generateWebhook request (Attempt {} of {})...", attempts, maxRetryAttempts);
            try {
                ResponseEntity<GenerateWebhookResponse> responseEntity = restTemplate.exchange(
                        generateWebhookUrl,
                        HttpMethod.POST,
                        entity,
                        GenerateWebhookResponse.class
                );

                log.info("GenerateWebhook API Response Status: {}", responseEntity.getStatusCode());
                if (responseEntity.getStatusCode().is2xxSuccessful() && responseEntity.getBody() != null) {
                    return responseEntity.getBody();
                } else {
                    log.warn("Non-successful status code returned from generateWebhook API: {}", responseEntity.getStatusCode());
                }
            } catch (Exception e) {
                log.warn("Error calling generateWebhook API on attempt {}: {}", attempts, e.getMessage());
            }

            if (attempts < maxRetryAttempts) {
                log.info("Backing off for {} ms before retry...", retryBackoffMs * attempts);
                Thread.sleep(retryBackoffMs * attempts); // Exponential backoff scaling with attempt index
            }
        }
        return null;
    }

    private void submitSolutionWithRetry(String webhookUrl, String accessToken) throws InterruptedException {
        SubmitQueryRequest requestPayload = SubmitQueryRequest.builder()
                .finalQuery(finalSqlQuery)
                .build();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        // Set accessToken directly. Testing showed the backend expects raw token without "Bearer " prefix.
        headers.set("Authorization", accessToken);

        HttpEntity<SubmitQueryRequest> entity = new HttpEntity<>(requestPayload, headers);
        int attempts = 0;

        while (attempts < maxRetryAttempts) {
            attempts++;
            log.info("Submitting SQL solution (Attempt {} of {})...", attempts, maxRetryAttempts);
            try {
                ResponseEntity<String> responseEntity = restTemplate.exchange(
                        webhookUrl,
                        HttpMethod.POST,
                        entity,
                        String.class
                );

                log.info("Submission Response Status: {}", responseEntity.getStatusCode());
                log.info("Submission Response Body: {}", responseEntity.getBody());

                if (responseEntity.getStatusCode().is2xxSuccessful()) {
                    log.info("✅ SQL solution successfully submitted to webhook!");
                    return;
                } else {
                    log.warn("Non-successful status code returned from submission: {}", responseEntity.getStatusCode());
                }
            } catch (Exception e) {
                log.warn("Error submitting solution on attempt {}: {}", attempts, e.getMessage());
            }

            if (attempts < maxRetryAttempts) {
                log.info("Backing off for {} ms before retry...", retryBackoffMs * attempts);
                Thread.sleep(retryBackoffMs * attempts); // Exponential backoff scaling with attempt index
            }
        }
        throw new IllegalStateException("Failed to submit SQL solution to webhook after " + maxRetryAttempts + " attempts");
    }
}
