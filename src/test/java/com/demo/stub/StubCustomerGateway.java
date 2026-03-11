package com.demo.stub;

import com.demo.exception.CustomerNotFoundException;
import com.demo.exception.CustomerServiceException;
import com.demo.gateway.CustomerGateway;
import com.demo.model.Customer;

import java.util.HashMap;
import java.util.Map;

/**
 * ============================================================
 * Test stub implementation of CustomerGateway
 * ============================================================
 *
 * This is NOT a mock — it's a real implementation that returns
 * controlled data for test scenarios.
 *
 * Key difference from WireMock:
 *   - No HTTP, no JSON, no network
 *   - Compile-time safe (refactor-friendly)
 *   - Business intent is crystal clear
 *   - Runs in microseconds
 *
 * ============================================================
 */
public class StubCustomerGateway implements CustomerGateway {

    private final Map<String, Customer> customers = new HashMap<>();
    private boolean serviceUnavailable = false;

    // ---- Builder-style setup methods ----

    public StubCustomerGateway withActiveCustomer(String id, double creditLimit) {
        customers.put(id, new Customer(id, "Test Customer", true, creditLimit));
        return this;
    }

    public StubCustomerGateway withInactiveCustomer(String id) {
        customers.put(id, new Customer(id, "Test Customer", false, 0.0));
        return this;
    }

    public StubCustomerGateway withServiceUnavailable() {
        this.serviceUnavailable = true;
        return this;
    }

    // ---- Gateway implementation ----

    @Override
    public Customer getCustomer(String customerId) {
        if (serviceUnavailable) {
            throw new CustomerServiceException("Stub: service unavailable");
        }
        Customer customer = customers.get(customerId);
        if (customer == null) {
            throw new CustomerNotFoundException("Stub: customer not found: " + customerId);
        }
        return customer;
    }
}
