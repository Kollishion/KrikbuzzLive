package live.krikbuzz.realtime;

import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class DltReplayService {
    private final String bootstrapServers;
    private final String eventsTopic;
    private final KafkaTemplate<Object, Object> kafka;
    public DltReplayService(@Value("${spring.kafka.bootstrap-servers}") String bootstrapServers,
                            @Value("${match.events.topic:match.events.v1}") String eventsTopic,
                            KafkaTemplate<Object, Object> kafka) {
        this.bootstrapServers = bootstrapServers; this.eventsTopic = eventsTopic; this.kafka = kafka;
    }

    public ReplayResult replay(String dltTopic, int partition, long offset) {
        if (!dltTopic.equals(eventsTopic + ".DLT") || partition < 0 || offset < 0) throw new IllegalArgumentException("Invalid dead-letter location");
        Map<String, Object> properties = new HashMap<>();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "dlt-replay-" + UUID.randomUUID());
        properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.REQUEST_TIMEOUT_MS_CONFIG, 5000);
        properties.put(ConsumerConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, 5000);
        try (var consumer = new KafkaConsumer<String, String>(properties)) {
            var location = new org.apache.kafka.common.TopicPartition(dltTopic, partition);
            consumer.assign(java.util.List.of(location));
            consumer.seek(location, offset);
            ConsumerRecord<String, String> record = consumer.poll(Duration.ofSeconds(5)).records(location).stream()
                    .filter(candidate -> candidate.offset() == offset).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Dead-letter record was not found"));
            String originalTopic = headerString(record, "kafka_dlt-original-topic");
            int originalPartition = headerInt(record, "kafka_dlt-original-partition");
            if (!eventsTopic.equals(originalTopic) || originalPartition < 0) throw new IllegalArgumentException("Dead-letter original topic headers are invalid");
            kafka.send(originalTopic, originalPartition, record.key(), record.value()).get(5, TimeUnit.SECONDS);
            return new ReplayResult(originalTopic, originalPartition, offset, record.key());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Dead-letter replay was interrupted", e);
        } catch (Exception e) {
            if (e instanceof RuntimeException runtime) throw runtime;
            throw new IllegalStateException("Dead-letter replay failed", e);
        }
    }

    private String headerString(ConsumerRecord<String, String> record, String name) {
        Header header = record.headers().lastHeader(name);
        if (header == null) throw new IllegalArgumentException("Missing dead-letter header " + name);
        return new String(header.value(), java.nio.charset.StandardCharsets.UTF_8);
    }
    private int headerInt(ConsumerRecord<String, String> record, String name) {
        Header header = record.headers().lastHeader(name);
        if (header == null) throw new IllegalArgumentException("Missing dead-letter header " + name);
        byte[] value = header.value();
        return value.length == Integer.BYTES ? ByteBuffer.wrap(value).getInt() : Integer.parseInt(new String(value, java.nio.charset.StandardCharsets.UTF_8));
    }
    public record ReplayResult(String topic, int partition, long dltOffset, String key) {}
}
