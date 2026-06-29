package dev.mvalentim.kafkalab.outbox.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Table(name = "outbox_events")
@Entity
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String aggregateType; // ex order
    private String aggregateId; // ex id do pedido
    private String eventType; // ex OrderPlaced

    @Column(columnDefinition = "text")
    private String payload; //json do evento

    private Instant createdAt;
    private boolean published; //false ate o relay publicar no fafka

    public OutboxEvent() {
    }

    public OutboxEvent(String aggregateType, String aggregateId, String eventType, String payload) {
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.payload = payload;
        this.createdAt = Instant.now();
        this.published = false;
    }

    public UUID getId() {
        return id;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public boolean isPublished() {
        return published;
    }

    public void markPublished(){
        this.published = true;
    }

    public String getAggregateId() {
        return aggregateId;
    }
}
