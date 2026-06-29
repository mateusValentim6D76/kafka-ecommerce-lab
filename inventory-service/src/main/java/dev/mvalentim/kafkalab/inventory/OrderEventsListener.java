package dev.mvalentim.kafkalab.inventory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventsListener {

    private static final Logger log = LoggerFactory.getLogger(OrderEventsListener.class);

    @KafkaListener(topics = "order-events")
    public void onOrderPlaced(String message) {
        log.info("[inventory] Pedido recebido, reservando estoque -> {}", message);
    }
}
