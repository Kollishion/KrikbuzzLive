package live.krikbuzz.app;

import java.util.List;
import live.krikbuzz.common.MatchEvent;
import live.krikbuzz.match.OutboxPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class RedisOutboxPublisher implements OutboxPublisher {
    private static final DefaultRedisScript<Long> DEDUPLICATE_AND_PUBLISH = new DefaultRedisScript<>(
            "if redis.call('SET', KEYS[1], '1', 'NX', 'EX', 604800) then return redis.call('PUBLISH', ARGV[1], ARGV[2]) end return -1", Long.class);
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    public RedisOutboxPublisher(StringRedisTemplate redis, ObjectMapper mapper) {
        this.redis = redis;
        this.mapper = mapper;
    }

    @Override public void publish(String key, MatchEvent event) {
        try {
            Long result = redis.execute(DEDUPLICATE_AND_PUBLISH,
                    List.of("match:event:" + event.matchId() + ":" + event.eventId()),
                    "match:" + event.matchId(), mapper.writeValueAsString(event.payload()));
            if (result == null) throw new IllegalStateException("Redis did not acknowledge match event " + event.eventId());
        } catch (Exception exception) {
            throw new IllegalStateException("Redis did not acknowledge match event " + event.eventId(), exception);
        }
    }
}
