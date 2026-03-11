package com.demo.stub;

import com.demo.model.Order;
import com.demo.model.Order.OrderStatus;
import com.demo.model.OrderRequest;
import com.demo.service.OrderService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ============================================================
 * APPROACH 2: Interface-based Stub Tests
 * ============================================================
 *
 * What happens here:
 *   - NO Spring context — plain Java objects
 *   - StubCustomerGateway injected directly
 *   - No HTTP, no network, no JSON
 *   - Business logic tested in isolation
 *
 * Strengths:
 *   ✅ Blazing fast (microseconds, not milliseconds)
 *   ✅ Compile-time safe — rename a field, test breaks immediately
 *   ✅ Readable — business intent is obvious
 *   ✅ Easy to maintain — no JSON fixtures
 *   ✅ Refactor-friendly
 *
 * Weaknesses:
 *   ❌ HTTP layer NOT tested
 *   ❌ Serialization bugs won't be caught here
 *   ❌ Contract drift possible (stub may diverge from real service)
 *
 * ============================================================
 *
 * Notice how much cleaner the test setup is compared to WireMock.
 * No @SpringBootTest, no server setup, no JSON strings.
 * Just: "give me a service with this stub, run this scenario."
 *
 */
@DisplayName("Interface Stub Approach: Domain-level tests")
class OrderServiceStubTest {

    // -------------------------------------------------------
    // Scenario 1: Active customer — order should be CREATED
    // -------------------------------------------------------
    @Test
    @DisplayName("Scenario 1 [Stub]: Active customer with sufficient credit → order CREATED")
    void shouldCreateOrder_whenCustomerIsActiveAndHasSufficientCredit() {
        // Arrange — no HTTP, no JSON, just a stub
        var gateway = new StubCustomerGateway()
                .withActiveCustomer("CUST-001", 1000.0);

        var orderService = new OrderService(gateway);

        // Act
        Order order = orderService.createOrder(new OrderRequest("CUST-001", 500.0));

        // Assert — same assertions as WireMock, different path to get here
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(order.getCustomerId()).isEqualTo("CUST-001");
        assertThat(order.getAmount()).isEqualTo(500.0);
    }

    // -------------------------------------------------------
    // Scenario 2: Inactive customer — order should be REJECTED
    // -------------------------------------------------------
    @Test
    @DisplayName("Scenario 2 [Stub]: Inactive customer → order REJECTED")
    void shouldRejectOrder_whenCustomerIsInactive() {
        var gateway = new StubCustomerGateway()
                .withInactiveCustomer("CUST-002");

        var orderService = new OrderService(gateway);

        Order order = orderService.createOrder(new OrderRequest("CUST-002", 100.0));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
    }

    // -------------------------------------------------------
    // Scenario 3: Customer not found
    // -------------------------------------------------------
    @Test
    @DisplayName("Scenario 3 [Stub]: Customer not found → order REJECTED")
    void shouldRejectOrder_whenCustomerNotFound() {
        var gateway = new StubCustomerGateway(); // no customers registered

        var orderService = new OrderService(gateway);

        Order order = orderService.createOrder(new OrderRequest("CUST-999", 100.0));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
    }

    // -------------------------------------------------------
    // Scenario 4: Customer service unavailable
    // -------------------------------------------------------
    @Test
    @DisplayName("Scenario 4 [Stub]: Customer service unavailable → order FAILED")
    void shouldFailOrder_whenCustomerServiceIsUnavailable() {
        var gateway = new StubCustomerGateway()
                .withServiceUnavailable();

        var orderService = new OrderService(gateway);

        Order order = orderService.createOrder(new OrderRequest("CUST-001", 100.0));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.FAILED);
    }

    // -------------------------------------------------------
    // Scenario 5: Amount exceeds credit limit
    // -------------------------------------------------------
    @Test
    @DisplayName("Scenario 5 [Stub]: Amount exceeds credit limit → order REJECTED")
    void shouldRejectOrder_whenAmountExceedsCreditLimit() {
        var gateway = new StubCustomerGateway()
                .withActiveCustomer("CUST-001", 100.0); // only 100 credit

        var orderService = new OrderService(gateway);

        Order order = orderService.createOrder(new OrderRequest("CUST-001", 500.0)); // asking for 500

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
    }
}
