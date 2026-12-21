package live.krikbuzz.app.chat;

import java.time.Instant;

public record ChatMessage(String id, String type, String matchId, String userId, String name, String text, Instant createdAt) {}
