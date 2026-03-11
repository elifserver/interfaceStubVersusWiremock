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

import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@DisplayName("WireMock Approach (with stub builder): HTTP-level integration tests")
class OrderServiceWireMockWithStubsTest {

    static WireMockServer wireMockServer;
    CustomerServiceStubs stubs;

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
    void setUp() {
        wireMockServer.resetAll();
        stubs = new CustomerServiceStubs(wireMockServer);
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("customer.service.url", wireMockServer::baseUrl);
    }

    @Test
    @DisplayName("Scenario 1: Active customer with sufficient credit → order CREATED")
    void shouldCreateOrder_whenCustomerIsActiveAndHasSufficientCredit() {
        stubs.activeCustomer("CUST-001", 1000.0);

        Order order = orderService.createOrder(new OrderRequest("CUST-001", 500.0));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(order.getCustomerId()).isEqualTo("CUST-001");
        assertThat(order.getAmount()).isEqualTo(500.0);
        wireMockServer.verify(getRequestedFor(urlEqualTo("/customers/CUST-001")));
    }

    @Test
    @DisplayName("Scenario 2: Inactive customer → order REJECTED")
    void shouldRejectOrder_whenCustomerIsInactive() {
        stubs.inactiveCustomer("CUST-002");

        Order order = orderService.createOrder(new OrderRequest("CUST-002", 100.0));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
    }

    @Test
    @DisplayName("Scenario 3: Customer not found (404) → order REJECTED")
    void shouldRejectOrder_whenCustomerNotFound() {
        stubs.customerNotFound("CUST-999");

        Order order = orderService.createOrder(new OrderRequest("CUST-999", 100.0));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
    }

    @Test
    @DisplayName("Scenario 4: Customer service down (500) → order FAILED")
    void shouldFailOrder_whenCustomerServiceIsUnavailable() {
        stubs.serviceUnavailable("CUST-001");

        Order order = orderService.createOrder(new OrderRequest("CUST-001", 100.0));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.FAILED);
    }

    @Test
    @DisplayName("Scenario 5: Amount exceeds credit limit → order REJECTED")
    void shouldRejectOrder_whenAmountExceedsCreditLimit() {
        stubs.activeCustomer("CUST-001", 100.0);

        Order order = orderService.createOrder(new OrderRequest("CUST-001", 500.0));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
    }
}
