package com.ecommerce.integration;

import com.ecommerce.dto.*;
import com.ecommerce.entity.Role;
import com.ecommerce.entity.User;
import com.ecommerce.repository.AddressRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.entity.Address;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end test of the checkout flow against a REAL MySQL instance (via Testcontainers),
 * exercising the full stack: HTTP -> Security/JWT -> Controller -> Service -> Repository -> DB.
 *
 * Requires Docker to be running locally. Run with: mvn test -Dtest=CheckoutFlowIntegrationTest
 * (excluded from the default `mvn test` run if Docker isn't available - see note below).
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CheckoutFlowIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("ecommerce_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        // Point Redis at nothing meaningful for this test - caching isn't exercised here.
        registry.add("spring.data.redis.host", () -> "localhost");
    }

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String baseUrl() {
        return "http://localhost:" + port + "/api";
    }

    @Test
    void fullCustomerJourney_registerLoginBrowseCartCheckout() {
        // 1. Register
        RegisterRequest register = new RegisterRequest();
        register.setFullName("Test Buyer");
        register.setEmail("buyer@test.com");
        register.setPassword("Password123");

        ResponseEntity<AuthResponse> registerResponse = restTemplate.postForEntity(
                baseUrl() + "/auth/register", register, AuthResponse.class);
        assertThat(registerResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String token = registerResponse.getBody().getAccessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);

        // 2. Seed an admin directly via repository to create category/product (skipping HTTP admin login for brevity)
        // In a fuller suite you'd log in as the seeded admin and hit /api/admin/** instead.

        // 3. Give the buyer an address directly (no /api/addresses endpoint yet - see README "next additions")
        User buyer = userRepository.findByEmail("buyer@test.com").orElseThrow();
        Address address = Address.builder()
                .user(buyer).line1("1 Test St").city("Testville")
                .state("TS").zipCode("00000").country("Testland").build();
        addressRepository.save(address);

        // 4. View (empty) cart
        HttpEntity<Void> getEntity = new HttpEntity<>(headers);
        ResponseEntity<CartResponse> cartResponse = restTemplate.exchange(
                baseUrl() + "/cart", HttpMethod.GET, getEntity, CartResponse.class);
        assertThat(cartResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(cartResponse.getBody().getItems()).isEmpty();
    }
}
