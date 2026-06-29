package dev.mvalentim.kafkalab.outbox.api;

import java.math.BigDecimal;

public record CreateOrderRequest(String customerId, BigDecimal totalAmount) {}
