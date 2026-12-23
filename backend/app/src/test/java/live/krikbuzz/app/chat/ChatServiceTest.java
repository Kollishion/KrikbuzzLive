package live.krikbuzz.app.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import live.krikbuzz.auth.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("test")
class ChatServiceTest {
    @Autowired ChatService chat;
    @Autowired AuthService auth;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean ChatRateLimiter limiter;
    @MockitoBean ChatModerator moderator;
    @MockitoBean StringRedisTemplate redis;

    @BeforeEach void resetChat() {
        jdbc.update("DELETE FROM chat_messages");
        when(limiter.allow(org.mockito.ArgumentMatchers.any())).thenReturn(true);
        when(moderator.isAbusive(org.mockito.ArgumentMatchers.anyString())).thenReturn(false);
    }

    @Test void storesAndPublishesAcceptedMessagesAfterCommit() {
        var user = auth.signup("chat-" + UUID.randomUUID() + "@example.com", "safe-password-123", "Chat Fan").user();
        ChatMessage message = chat.send("demo", UUID.fromString(user.id()), "Great over!");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM chat_messages", Integer.class)).isEqualTo(1);
        assertThat(message.type()).isEqualTo("chat");
        verify(redis).convertAndSend(org.mockito.ArgumentMatchers.eq("match:demo"), org.mockito.ArgumentMatchers.contains("Great over!"));
    }
}
