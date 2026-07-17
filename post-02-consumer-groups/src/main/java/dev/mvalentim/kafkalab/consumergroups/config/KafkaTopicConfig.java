package dev.mvalentim.kafkalab.consumergroups.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic ordersV2Topic() {
        return TopicBuilder.name("orders.v2")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
