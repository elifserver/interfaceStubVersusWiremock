package com.demo.service;

import com.demo.exception.CustomerNotFoundException;
import com.demo.exception.CustomerServiceException;
import com.demo.gateway.CustomerGateway;
import com.demo.model.Customer;
import com.demo.model.Order;
import com.demo.model.Order.OrderStatus;
import com.demo.model.OrderRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Core business logic — depends only on CustomerGateway interface.
 *
 * Business rules:
 *   1. Customer must exist
 *   2. Customer must be active
 *   3. Order amount must not exceed customer's credit limit
 *
 * This class has NO knowledge of WireMock, HTTP, or test stubs.
 * That's the point.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final CustomerGateway customerGateway;

    public Order createOrder(OrderRequest request) {
        log.info("Creating order for customer {} with amount {}", request.getCustomerId(), request.getAmount());

        Customer customer;
        try {
            customer = customerGateway.getCustomer(request.getCustomerId());
        } catch (CustomerNotFoundException e) {
            log.warn("Order rejected — customer not found: {}", request.getCustomerId());
            return rejectedOrder(request, "Customer not found");
        } catch (CustomerServiceException e) {
            log.error("Order failed — customer service unavailable: {}", e.getMessage());
            return failedOrder(request, "Customer service unavailable");
        }

        // Rule 1: Customer must be active
        if (!customer.isActive()) {
            log.warn("Order rejected — customer {} is inactive", customer.getId());
            return rejectedOrder(request, "Customer is inactive");
        }

        // Rule 2: Amount must not exceed credit limit
        if (request.getAmount() > customer.getCreditLimit()) {
            log.warn("Order rejected — amount {} exceeds credit limit {}", request.getAmount(), customer.getCreditLimit());
            return rejectedOrder(request, "Amount exceeds credit limit");
        }

        log.info("Order created successfully for customer {}", customer.getId());
        return new Order(UUID.randomUUID().toString(), customer.getId(), request.getAmount(), OrderStatus.CREATED);
    }

    private Order rejectedOrder(OrderRequest request, String reason) {
        log.info("Order rejected: {}", reason);
        return new Order(UUID.randomUUID().toString(), request.getCustomerId(), request.getAmount(), OrderStatus.REJECTED);
    }

    private Order failedOrder(OrderRequest request, String reason) {
        log.info("Order failed: {}", reason);
        return new Order(UUID.randomUUID().toString(), request.getCustomerId(), request.getAmount(), OrderStatus.FAILED);
    }
}
