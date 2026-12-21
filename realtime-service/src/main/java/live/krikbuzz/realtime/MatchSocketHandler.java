package live.krikbuzz.realtime;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class MatchSocketHandler extends TextWebSocketHandler {
    private final ConcurrentHashMap<String, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();

    @Override public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String matchId = matchId(session);
        if (matchId == null || matchId.isBlank()) {
            session.close(CloseStatus.BAD_DATA.withReason("matchId is required"));
            return;
        }
        session.getAttributes().put("matchId", matchId);
        sessions.computeIfAbsent(matchId, ignored -> ConcurrentHashMap.newKeySet()).add(session);
    }

    @Override public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Object match = session.getAttributes().get("matchId");
        if (match != null) sessions.computeIfPresent(match.toString(), (id, clients) -> {
            clients.remove(session);
            return clients.isEmpty() ? null : clients;
        });
    }

    public void broadcast(String matchId, String payload) {
        Set<WebSocketSession> clients = sessions.get(matchId);
        if (clients == null) return;
        for (WebSocketSession session : clients) {
            try {
                synchronized (session) {
                    if (session.isOpen()) session.sendMessage(new TextMessage(payload));
                }
            } catch (IOException ex) {
                try { session.close(CloseStatus.SESSION_NOT_RELIABLE); } catch (IOException ignored) { }
            }
        }
    }

    private String matchId(WebSocketSession session) {
        String query = session.getUri() == null ? null : session.getUri().getQuery();
        if (query == null) return null;
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2 && parts[0].equals("matchId")) return parts[1];
        }
        return null;
    }
}
