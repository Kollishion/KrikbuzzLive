package live.krikbuzz.match;

import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import live.krikbuzz.common.MatchEvent;

@Component
class KafkaOutboxPublisher implements OutboxPublisher {
    private final KafkaTemplate<String, String> kafka;
    private final com.fasterxml.jackson.databind.ObjectMapper mapper;
    private final String topic;
    KafkaOutboxPublisher(KafkaTemplate<String, String> kafka, com.fasterxml.jackson.databind.ObjectMapper mapper,
                         @Value("${match.events.topic:match.events.v1}") String topic) {
        this.kafka = kafka; this.mapper = mapper; this.topic = topic;
    }
    @Override public void publish(String key, MatchEvent event) {
        try {
            kafka.send(topic, key, mapper.writeValueAsString(event)).get(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException("Kafka did not acknowledge match event " + event.eventId(), e);
        }
    }
}

@Configuration
@ConditionalOnProperty(name = "outbox.relay.enabled", havingValue = "true", matchIfMissing = true)
class MatchKafkaTopics {
    @Bean NewTopic matchEventsTopic(@Value("${match.events.topic:match.events.v1}") String topic) {
        return new NewTopic(topic, 3, (short) 1);
    }
    @Bean NewTopic matchEventsDltTopic(@Value("${match.events.topic:match.events.v1}") String topic) {
        return new NewTopic(topic + ".DLT", 3, (short) 1);
    }
}
