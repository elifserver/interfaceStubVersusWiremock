package com.demo.wiremock;

import com.github.tomakehurst.wiremock.WireMockServer;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

public class CustomerServiceStubs {

    private final WireMockServer server;

    public CustomerServiceStubs(WireMockServer server) {
        this.server = server;
    }

    public void activeCustomer(String customerId, double creditLimit) {
        server.stubFor(get(urlEqualTo("/customers/" + customerId))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(String.format("""
                                {
                                  "id": "%s",
                                  "name": "Test Customer",
                                  "active": true,
                                  "creditLimit": %s
                                }
                                """, customerId, creditLimit))));
    }

    public void inactiveCustomer(String customerId) {
        server.stubFor(get(urlEqualTo("/customers/" + customerId))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(String.format("""
                                {
                                  "id": "%s",
                                  "name": "Test Customer",
                                  "active": false,
                                  "creditLimit": 1000.0
                                }
                                """, customerId))));
    }

    public void customerNotFound(String customerId) {
        server.stubFor(get(urlEqualTo("/customers/" + customerId))
                .willReturn(aResponse()
                        .withStatus(404)));
    }

    public void serviceUnavailable(String customerId) {
        server.stubFor(get(urlEqualTo("/customers/" + customerId))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Internal Server Error")));
    }
}
