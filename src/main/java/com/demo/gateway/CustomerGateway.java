package com.demo.gateway;

import com.demo.model.Customer;

/**
 * Gateway interface for customer service dependency.
 *
 * This is the KEY design decision that enables both testing approaches:
 *
 * - WireMock tests use HttpCustomerGateway (real HTTP) + WireMock server
 * - Interface-stub tests use StubCustomerGateway (fake implementation)
 *
 * Both test the same OrderService behaviour — only the boundary differs.
 */
public interface CustomerGateway {

    /**
     * Fetch customer by ID.
     *
     * @throws CustomerNotFoundException if customer does not exist (404)
     * @throws CustomerServiceException  if customer service is unavailable (5xx)
     */
    Customer getCustomer(String customerId);
}
