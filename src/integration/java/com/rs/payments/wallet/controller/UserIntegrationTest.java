package com.rs.payments.wallet.controller;

import com.rs.payments.wallet.BaseIntegrationTest;
import com.rs.payments.wallet.dto.CreateUserRequest;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestTemplate;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class UserIntegrationTest extends BaseIntegrationTest {

    private final RestTemplate restTemplate = new RestTemplate();

    @Test
    void shouldCreateUser() {
        String uniqueSuffix = UUID.randomUUID().toString().substring(0, 8);
        CreateUserRequest request = new CreateUserRequest("user_" + uniqueSuffix, "test_" + uniqueSuffix + "@example.com");

        String url = "http://localhost:" + port + "/users";

        // Use exchange with ParameterizedTypeReference to safely get a Map
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                url, HttpMethod.POST, new HttpEntity<>(request),
                new ParameterizedTypeReference<Map<String, Object>>() {}
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("username")).isEqualTo(request.getUsername());
        assertThat(response.getBody().get("id")).isNotNull();
    }

    @Test
    void shouldCreateUserAndIgnoreProvidedId() {
        UUID providedId = UUID.randomUUID();
        String uniqueSuffix = UUID.randomUUID().toString().substring(0, 8);
        String jsonRequest = String.format(
                "{\"id\":\"%s\", \"username\":\"forced_%s\", \"email\":\"forced_%s@example.com\"}",
                providedId, uniqueSuffix, uniqueSuffix
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<>(jsonRequest, headers);

        String url = "http://localhost:" + port + "/users";
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                url, HttpMethod.POST, entity,
                new ParameterizedTypeReference<Map<String, Object>>() {}
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        // Verify the server-generated ID is NOT the one we tried to force
        String returnedId = response.getBody().get("id").toString();
        assertThat(returnedId).isNotEqualTo(providedId.toString());
    }
}