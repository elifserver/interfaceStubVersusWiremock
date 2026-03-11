package com.demo.gateway;

import com.demo.exception.CustomerNotFoundException;
import com.demo.exception.CustomerServiceException;
import com.demo.model.Customer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

/**
 * Production implementation — calls real Customer Service over HTTP.
 *
 * Used in:
 *   - Production
 *   - WireMock integration tests (HTTP layer exercised)
 *
 * NOT used in:
 *   - Interface-stub tests (StubCustomerGateway is used instead)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HttpCustomerGateway implements CustomerGateway {

    private final WebClient webClient;

    @Override
    public Customer getCustomer(String customerId) {
        log.info("Fetching customer {} from Customer Service", customerId);
        try {
            return webClient.get()
                    .uri("/customers/{id}", customerId)
                    .retrieve()
                    .bodyToMono(Customer.class)
                    .block();
        } catch (WebClientResponseException.NotFound e) {
            throw new CustomerNotFoundException("Customer not found: " + customerId);
        } catch (Exception e) {
            throw new CustomerServiceException("Customer service unavailable: " + e.getMessage());
        }
    }
}
