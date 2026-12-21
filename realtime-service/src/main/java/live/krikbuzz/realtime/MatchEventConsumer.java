package live.krikbuzz.realtime;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "realtime.kafka.consumer.enabled", havingValue = "true", matchIfMissing = true)
public class MatchEventConsumer {
    private static final DefaultRedisScript<Long> DEDUPLICATE_AND_PUBLISH = new DefaultRedisScript<>(
            "if redis.call('SET', KEYS[1], '1', 'NX') then return redis.call('PUBLISH', ARGV[1], ARGV[2]) end return -1", Long.class);
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final String topic;

    public MatchEventConsumer(StringRedisTemplate redis, ObjectMapper mapper,
                              @Value("${match.events.topic:match.events.v1}") String topic) {
        this.redis = redis;
        this.mapper = mapper;
        this.topic = topic;
    }

    @KafkaListener(topics = "${match.events.topic:match.events.v1}")
    public void onEvent(String json) throws Exception {
        JsonNode event = mapper.readTree(json);
        String matchId = event.path("matchId").asText();
        String kind = event.path("kind").asText();
        String eventId = event.path("eventId").asText();
        long seq = event.path("seq").asLong(-1);
        JsonNode payload = event.path("payload");
        if (eventId.isBlank() || matchId.isBlank() || kind.isBlank() || seq < 0 || payload.isMissingNode() || !payload.isObject()) {
            throw new InvalidMatchEventException("Event is missing eventId, matchId, kind, seq, or object payload");
        }
        if ("ball".equals(kind)) {
            if (!payload.path("matchId").asText().equals(matchId) || payload.path("seq").asLong(-2) != seq
                    || !"ball".equals(payload.path("type").asText())) {
                throw new InvalidMatchEventException("Ball payload does not match its event envelope");
            }
        }
        redis.execute(DEDUPLICATE_AND_PUBLISH, java.util.List.of("realtime:processed:" + matchId + ":" + eventId),
                "match:" + matchId, mapper.writeValueAsString(payload));
    }
}
