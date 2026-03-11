package com.demo.wiremock;

import com.demo.model.Order;
import com.demo.model.Order.OrderStatus;
import com.demo.model.OrderRequest;
import com.demo.service.OrderService;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * ============================================================
 * APPROACH 1: WireMock Integration Tests
 * ============================================================
 *
 * What happens here:
 *   - Full Spring context loads
 *   - WireMock starts an actual HTTP server
 *   - HttpCustomerGateway makes real HTTP calls
 *   - HTTP serialization, headers, status codes all exercised
 *
 * Strengths:
 *   ✅ Tests real HTTP behaviour
 *   ✅ Catches serialization/deserialization bugs
 *   ✅ Validates HTTP contract (status codes, headers)
 *   ✅ Detects integration issues early
 *
 * Weaknesses:
 *   ❌ Slower (HTTP overhead + full context)
 *   ❌ JSON fixtures can drift from production
 *   ❌ More setup boilerplate
 *   ❌ Brittle if response format changes
 *
 * ============================================================
 */
@SpringBootTest
@DisplayName("WireMock Approach: HTTP-level integration tests")
class OrderServiceWireMockTest {

    static WireMockServer wireMockServer;

    @Autowired
    OrderService orderService;

    @BeforeAll
    static void startWireMock() {
        wireMockServer = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMockServer.start();
    }

    @AfterAll
    static void stopWireMock() {
        wireMockServer.stop();
    }

    @BeforeEach
    void resetStubs() {
        wireMockServer.resetAll();
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("customer.service.url", wireMockServer::baseUrl);
    }

    // -------------------------------------------------------
    // Scenario 1: Active customer — order should be CREATED
    // -------------------------------------------------------
    @Test
    @DisplayName("Scenario 1 [WireMock]: Active customer with sufficient credit → order CREATED")
    void shouldCreateOrder_whenCustomerIsActiveAndHasSufficientCredit() {
        // Arrange — stub the HTTP endpoint
        wireMockServer.stubFor(get(urlEqualTo("/customers/CUST-001"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "id": "CUST-001",
                                  "name": "Alice",
                                  "active": true,
                                  "creditLimit": 1000.0
                                }
                                """)));

        // Act
        Order order = orderService.createOrder(new OrderRequest("CUST-001", 500.0));

        // Assert
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(order.getCustomerId()).isEqualTo("CUST-001");
        assertThat(order.getAmount()).isEqualTo(500.0);

        // WireMock bonus: verify the HTTP call was actually made
        wireMockServer.verify(getRequestedFor(urlEqualTo("/customers/CUST-001")));
    }

    // -------------------------------------------------------
    // Scenario 2: Inactive customer — order should be REJECTED
    // -------------------------------------------------------
    @Test
    @DisplayName("Scenario 2 [WireMock]: Inactive customer → order REJECTED")
    void shouldRejectOrder_whenCustomerIsInactive() {
        wireMockServer.stubFor(get(urlEqualTo("/customers/CUST-002"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "id": "CUST-002",
                                  "name": "Bob",
                                  "active": false,
                                  "creditLimit": 1000.0
                                }
                                """)));

        Order order = orderService.createOrder(new OrderRequest("CUST-002", 100.0));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
    }

    // -------------------------------------------------------
    // Scenario 3: Customer service returns 404
    // -------------------------------------------------------
    @Test
    @DisplayName("Scenario 3 [WireMock]: Customer not found (404) → order REJECTED")
    void shouldRejectOrder_whenCustomerNotFound() {
        wireMockServer.stubFor(get(urlEqualTo("/customers/CUST-999"))
                .willReturn(aResponse()
                        .withStatus(404)));

        Order order = orderService.createOrder(new OrderRequest("CUST-999", 100.0));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
    }

    // -------------------------------------------------------
    // Scenario 4: Customer service is down (500) — WireMock shines here
    // -------------------------------------------------------
    @Test
    @DisplayName("Scenario 4 [WireMock]: Customer service down (500) → order FAILED")
    void shouldFailOrder_whenCustomerServiceIsUnavailable() {
        wireMockServer.stubFor(get(urlEqualTo("/customers/CUST-001"))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Internal Server Error")));

        Order order = orderService.createOrder(new OrderRequest("CUST-001", 100.0));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.FAILED);
    }

    // -------------------------------------------------------
    // Scenario 5: Amount exceeds credit limit
    // -------------------------------------------------------
    @Test
    @DisplayName("Scenario 5 [WireMock]: Amount exceeds credit limit → order REJECTED")
    void shouldRejectOrder_whenAmountExceedsCreditLimit() {
        wireMockServer.stubFor(get(urlEqualTo("/customers/CUST-001"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "id": "CUST-001",
                                  "name": "Alice",
                                  "active": true,
                                  "creditLimit": 100.0
                                }
                                """)));

        Order order = orderService.createOrder(new OrderRequest("CUST-001", 500.0));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
    }
}
