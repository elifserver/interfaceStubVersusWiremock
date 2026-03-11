package com.demo.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Order {
    private String id;
    private String customerId;
    private double amount;
    private OrderStatus status;

    public enum OrderStatus {
        CREATED, REJECTED, FAILED
    }
}
