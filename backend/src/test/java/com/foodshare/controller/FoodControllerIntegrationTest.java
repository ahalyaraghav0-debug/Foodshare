package com.foodshare.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;

import com.foodshare.dto.DonationDto;
import com.foodshare.dto.RequestDto;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class FoodControllerIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

        @Autowired
        private com.foodshare.repository.DonationRepository donationRepository;

        @Autowired
        private com.foodshare.repository.RequestRepository requestRepository;

        @BeforeEach
        void cleanup() {
                // ensure a clean in-memory database between tests
                donationRepository.deleteAll();
                requestRepository.deleteAll();
        }

    @Test
    void addDonationAndList() {
        DonationDto payload = new DonationDto();
        payload.setName("TestBread");
        payload.setQuantity(3);
        payload.setExpiry(LocalDate.now());
        payload.setLocation("TestVille");
        payload.setContact("tester@example.com");

        ResponseEntity<DonationDto> post = restTemplate.exchange(
                "/api/donations",
                HttpMethod.POST,
                new HttpEntity<>(payload),
                new ParameterizedTypeReference<DonationDto>() {}
        );
        assertThat(post.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(post.getBody()).isNotNull();
        assertThat(post.getBody().getName()).isEqualTo("TestBread");

        ResponseEntity<List<DonationDto>> list = restTemplate.exchange(
                "/api/donations",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<List<DonationDto>>() {}
        );
        assertThat(list.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(list.getBody()).anyMatch(d -> "TestBread".equals(d.getName()));
    }

    @Test
        void validationFailureReturns400() {
                DonationDto bad = new DonationDto();
                bad.setName("");
                bad.setQuantity(0);
                bad.setContact("");

                ResponseEntity<String> res = restTemplate.postForEntity("/api/donations", bad, String.class);
                assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(res.getBody()).contains("name");
                assertThat(res.getBody()).contains("quantity");
        }

    @Test
    void matchesIncludeCreatedDonationForRequest() {
        DonationDto donation = new DonationDto();
        donation.setName("Apple");
        donation.setQuantity(5);
        donation.setExpiry(LocalDate.now());
        donation.setLocation("Center");
        donation.setContact("donor@example.com");
        restTemplate.exchange(
                "/api/donations",
                HttpMethod.POST,
                new HttpEntity<>(donation),
                new ParameterizedTypeReference<DonationDto>() {}
        );

        RequestDto request = new RequestDto();
        request.setName("Apple");
        request.setQuantity(1);
        request.setExpiry(LocalDate.now());
        request.setLocation("Center");
        request.setContact("requester@example.com");
        restTemplate.exchange(
                "/api/requests",
                HttpMethod.POST,
                new HttpEntity<>(request),
                new ParameterizedTypeReference<RequestDto>() {}
        );

        ResponseEntity<List<DonationDto>> res = restTemplate.exchange(
                "/api/matches",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<List<DonationDto>>() {}
        );

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).anyMatch(d -> "Apple".equals(d.getName()) && "Center".equals(d.getLocation()));
    }
}
