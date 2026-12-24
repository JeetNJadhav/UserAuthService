package com.example.userauthservice.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserEventPublisher {
    static final String TOPIC = "user.events.v1";
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(UserEvent event) {
        try {
            kafka.send(TOPIC, event.userId().toString(), mapper.writeValueAsString(event))
                    .whenComplete((result, error) -> {
                        if (error != null) failed(event, error);
                    });
        } catch (JsonProcessingException | RuntimeException error) {
            failed(event, error);
        }
    }

    private void failed(UserEvent event, Throwable error) {
        log.warn("Kafka delivery failed for {} id={} cause={}",
                event.eventType(), event.eventId(), error.getClass().getSimpleName());
    }
}
