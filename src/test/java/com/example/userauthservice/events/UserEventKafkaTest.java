package com.example.userauthservice.events;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.Duration;
import java.util.UUID;

import static com.example.userauthservice.events.UserEventPublisher.TOPIC;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringJUnitConfig
@EmbeddedKafka(kraft = true, partitions = 1, topics = TOPIC,
        brokerProperties = "auto.create.topics.enable=false",
        bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@DirtiesContext
class UserEventKafkaTest {
    @Configuration
    @EnableTransactionManagement
    @Import({KafkaAutoConfiguration.class, UserEventPublisher.class})
    static class Config {
        @Bean ObjectMapper mapper() { return new ObjectMapper(); }
    }

    @Test
    void onlyCommittedEventsReachKafka(@Autowired EmbeddedKafkaBroker broker,
            @Autowired ApplicationEventPublisher events, @Autowired ObjectMapper json,
            @Autowired KafkaTemplate<String, String> kafka) throws Exception {
        DataSource db = mock(DataSource.class);
        when(db.getConnection()).thenReturn(mock(Connection.class));
        var tx = new TransactionTemplate(new DataSourceTransactionManager(db));
        var props = KafkaTestUtils.consumerProps("user-events-test", "false", broker);
        try (var consumer = new DefaultKafkaConsumerFactory<>(props,
                new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(consumer, TOPIC);
            UUID id = UUID.randomUUID();
            tx.executeWithoutResult(status -> {
                events.publishEvent(UserEvent.registered(id, "rollback@example.com"));
                status.setRollbackOnly();
            });
            var event = UserEvent.registered(id, "demo@example.com");
            tx.executeWithoutResult(status -> events.publishEvent(event));
            kafka.flush();
            var record = KafkaTestUtils.getSingleRecord(consumer, TOPIC, Duration.ofSeconds(10));
            assertEquals(id.toString(), record.key());
            assertNotNull(event.eventId());
            assertEquals(event, json.readValue(record.value(), UserEvent.class));
            var body = json.readTree(record.value());
            assertEquals("USER_REGISTERED", body.path("eventType").asText());
            assertEquals(event.eventId().toString(), body.path("eventId").asText());
            assertEquals("demo@example.com", body.path("emailId").asText());
            assertEquals(5, body.size());
            assertTrue(consumer.poll(Duration.ofMillis(500)).isEmpty());
        }
    }
}
