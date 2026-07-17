package dev.mvalentim.kafkalab.outbox.service;

import dev.mvalentim.kafkalab.outbox.domain.Order;
import dev.mvalentim.kafkalab.outbox.domain.OrderRepository;
import dev.mvalentim.kafkalab.outbox.domain.OutboxEvent;
import dev.mvalentim.kafkalab.outbox.domain.OutboxEventRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OutboxEventRepository outboxEventRepository;

    public OrderService(OrderRepository orderRepository, OutboxEventRepository outboxEventRepository) {
        this.orderRepository = orderRepository;
        this.outboxEventRepository = outboxEventRepository;
    }

    @Transactional
    public Order placerOrder(String customerId, BigDecimal totalAmount) {
        var saved = orderRepository.save(new Order(customerId, totalAmount, "CREATED", Instant.now()));

        var payload = "{\"orderId\":\"" + saved.getId()
                + "\",\"customerId\":\"" + customerId
                + "\",\"createdAt\":\"" + saved.getCreatedAt()
                + "\"}";

        var outboxEvent = new OutboxEvent("Order", saved.getId().toString(), "OrderPlaced", payload);
        outboxEventRepository.save(outboxEvent);

        return saved;
    }
}