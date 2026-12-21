package live.krikbuzz.app.chat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import live.krikbuzz.auth.User;
import live.krikbuzz.auth.UserRepository;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class ChatService {
    private final JdbcTemplate jdbc;
    private final UserRepository users;
    private final ChatRateLimiter limiter;
    private final ChatModerator moderator;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    public ChatService(JdbcTemplate jdbc, UserRepository users, ChatRateLimiter limiter, ChatModerator moderator,
                       StringRedisTemplate redis, ObjectMapper mapper) {
        this.jdbc = jdbc; this.users = users; this.limiter = limiter; this.moderator = moderator; this.redis = redis; this.mapper = mapper;
    }

    @Transactional
    public ChatMessage send(String matchId, UUID userId, String text) {
        User user = users.findById(userId).orElseThrow(() -> new ChatException(401, "unauthorized", "Account no longer exists"));
        try { jdbc.queryForObject("SELECT match_id FROM match_state WHERE match_id=?", String.class, matchId); }
        catch (EmptyResultDataAccessException exception) { throw new ChatException(404, "match_not_found", "Match was not found"); }
        if (!limiter.allow(userId)) throw new ChatException(429, "rate_limited", "You are sending messages too quickly");
        if (moderator.isAbusive(text)) throw new ChatException(422, "abusive_chat", "Message was rejected by moderation");
        ChatMessage message = new ChatMessage(UUID.randomUUID().toString(), "chat", matchId, userId.toString(), user.getName(), text, Instant.now());
        jdbc.update("INSERT INTO chat_messages(id,match_id,user_id,user_name,text,created_at) VALUES(?,?,?,?,?,?)",
                UUID.fromString(message.id()), matchId, userId, user.getName(), text, Timestamp.from(message.createdAt()));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() {
                    try { redis.convertAndSend("match:" + matchId, mapper.writeValueAsString(message)); }
                    catch (Exception exception) { System.getLogger(ChatService.class.getName()).log(System.Logger.Level.ERROR, "Could not publish stored chat message", exception); }
                }
            });
        }
        return message;
    }
}
