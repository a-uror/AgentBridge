package com.agentbridge.enterprise.dto;

import io.quarkus.runtime.annotations.RegisterForReflection;

import java.math.BigDecimal;

// Bean Validation is deferred (Phase 4). This module stays self-contained on Quarkus 3.9.5.
@RegisterForReflection
public class CreateOrderRequest {

    private String customerName;

    private String item;

    private Integer quantity;

    private BigDecimal price;

    // Getters and Setters

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getItem() {
        return item;
    }

    public void setItem(String item) {
        this.item = item;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }
}

