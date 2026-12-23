package live.krikbuzz.app.chat;

import java.util.List;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Component
public class ChatRateLimiter {
    private static final DefaultRedisScript<Long> ALLOW = new DefaultRedisScript<>(
            "redis.call('ZREMRANGEBYSCORE', KEYS[1], '-inf', ARGV[1]-10000); "
                    + "if redis.call('ZCARD', KEYS[1]) >= 5 then return 0 end; "
                    + "redis.call('ZADD', KEYS[1], ARGV[1], ARGV[2]); redis.call('PEXPIRE', KEYS[1], 20000); return 1", Long.class);
    private final StringRedisTemplate redis;
    public ChatRateLimiter(StringRedisTemplate redis) { this.redis = redis; }
    public boolean allow(UUID userId) {
        Long accepted = redis.execute(ALLOW, List.of("chat:rate:" + userId), Long.toString(System.currentTimeMillis()), UUID.randomUUID().toString());
        if (accepted == null) throw new IllegalStateException("Redis did not return a chat rate-limit decision");
        return accepted == 1L;
    }
}
