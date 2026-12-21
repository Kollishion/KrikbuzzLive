package live.krikbuzz.realtime;

import static org.assertj.core.api.Assertions.assertThat;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {"kafka.retry.interval-ms=10", "kafka.retry.count=3", "spring.kafka.consumer.auto-offset-reset=earliest", "match.events.topic=phase3.policy"})
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 3, topics = {"phase3.policy", "phase3.policy.DLT"}, bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@DirtiesContext
class KafkaDltPolicyIntegrationTest {
    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired EmbeddedKafkaBroker broker;
    @Autowired PolicyListener listener;
    @Autowired DltReplayService replay;
    @Autowired io.micrometer.core.instrument.MeterRegistry metrics;

    @Test void invalidEventGoesDirectlyToDltAndOtherFailureGetsThreeRetries() throws Exception {
        Map<String, Object> properties = KafkaTestUtils.consumerProps("phase3-dlt-assertions", "false", broker);
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        try (var deadLetters = new KafkaConsumer<String, String>(properties)) {
            deadLetters.subscribe(List.of("phase3.policy.DLT"));
            deadLetters.poll(Duration.ofMillis(100));
            kafka.send(new ProducerRecord<>("phase3.policy", 0, "demo", "invalid")).get();
            ConsumerRecord<String, String> invalid = next(deadLetters);
            assertThat(invalid.value()).isEqualTo("invalid");
            assertThat(listener.invalidAttempts()).isEqualTo(1);
            assertThat(invalid.headers().lastHeader("kafka_dlt-original-offset")).isNotNull();
            assertThat(invalid.headers().lastHeader("kafka_dlt-exception-message")).isNotNull();
            assertThat(metrics.counter("kafka.dlt.routed").count()).isEqualTo(1);

            replay.replay("phase3.policy.DLT", invalid.partition(), invalid.offset());
            ConsumerRecord<String, String> replayed = next(deadLetters);
            assertThat(replayed.value()).isEqualTo("invalid");
            assertThat(listener.invalidAttempts()).isEqualTo(2);

            kafka.send(new ProducerRecord<>("phase3.policy", 0, "demo", "transient")).get();
            ConsumerRecord<String, String> transientFailure = next(deadLetters);
            assertThat(transientFailure.value()).isEqualTo("transient");
            assertThat(listener.transientAttempts()).isEqualTo(4);
            assertThat(metrics.counter("kafka.dlt.routed").count()).isEqualTo(3);
        }
    }

    private ConsumerRecord<String, String> next(KafkaConsumer<String, String> consumer) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            var records = consumer.poll(Duration.ofMillis(200));
            if (!records.isEmpty()) return records.iterator().next();
        }
        throw new AssertionError("Timed out waiting for dead-letter record");
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ListenerConfiguration {
        @Bean PolicyListener policyListener() { return new PolicyListener(); }
    }

    static class PolicyListener {
        private final AtomicInteger invalidAttempts = new AtomicInteger();
        private final AtomicInteger transientAttempts = new AtomicInteger();
        @KafkaListener(topics = "phase3.policy", groupId = "phase3-policy-test")
        void accept(String message) {
            if (message.equals("invalid")) { invalidAttempts.incrementAndGet(); throw new InvalidMatchEventException("invalid test payload"); }
            if (message.equals("transient")) { transientAttempts.incrementAndGet(); throw new IllegalStateException("retryable test failure"); }
        }
        int invalidAttempts() { return invalidAttempts.get(); }
        int transientAttempts() { return transientAttempts.get(); }
    }
}
