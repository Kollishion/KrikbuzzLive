package live.krikbuzz.app;

import java.time.Duration;
import java.time.Instant;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
public class JwtRevocationService {

    private static final String PREFIX = "krikbuzz:revoked:";
    private final StringRedisTemplate redis;

    public JwtRevocationService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void revoke(Jwt jwt) {
        String jti = jwt.getId();

        if (jti == null || jti.isBlank()) {
            throw new IllegalArgumentException("JWT ID is missing");
        }

        Instant expiresAt = jwt.getExpiresAt();
        if (expiresAt == null) {
            throw new IllegalArgumentException("JWT expiration is missing");
        }

        Duration ttl = Duration.between(Instant.now(), expiresAt);

        if (!ttl.isNegative() && !ttl.isZero()) {
            redis.opsForValue().set(PREFIX + jti, "1", ttl);
        }
    }

    public boolean isRevoked(String jti) {
        return jti != null && Boolean.TRUE.equals(
                redis.hasKey(PREFIX + jti)
        );
    }
}
