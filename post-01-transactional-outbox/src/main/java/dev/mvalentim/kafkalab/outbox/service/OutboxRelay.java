package dev.mvalentim.kafkalab.outbox.service;

import dev.mvalentim.kafkalab.outbox.domain.OutboxEvent;
import dev.mvalentim.kafkalab.outbox.domain.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OutboxEventRepository outboxEventRepository;

    public OutboxRelay(OutboxEventRepository outboxEventRepository, KafkaTemplate<String, String> kafkaTemplate) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelay = 20000)
    @Transactional
    public void publishPendingEvent() {
        /*
         pega ate 100 eventos NAO travados por outra instancia
         O PageRequest.of(0, 100) vira LIMIT 100 no SQL
         O lock segura essas 100 linhas até o commit (quando viram published = true)
         entao outra instancia nunca pega as mesmas
         */

        List<OutboxEvent> pending = outboxEventRepository.findPendingForUpdateSkipLocked(PageRequest.of(0, 100));
        if (pending.isEmpty()) {
            return;
        }
        log.info("outbox relay: {} evento(s) pendente(s)", pending.size());

        for (OutboxEvent outboxEvent : pending) {
            try {
                kafkaTemplate.send("order-events", outboxEvent.getAggregateId(), outboxEvent.getPayload()).get();
                outboxEvent.markPublished();
                log.info("publicado: evento={} tipo={}", outboxEvent.getId(), outboxEvent.getEventType());
            } catch (Exception e) {
                log.error("Falha ao publicar evento {}, será realizado uma nova tentativa", outboxEvent.getId(), e);
            }
        }
    }
}
