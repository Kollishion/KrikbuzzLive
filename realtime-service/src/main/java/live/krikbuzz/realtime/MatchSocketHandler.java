package live.krikbuzz.realtime;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PingMessage;
import org.springframework.web.socket.PongMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;

@Component
public class MatchSocketHandler extends AbstractWebSocketHandler {
    private static final int QUEUE_CAPACITY = 128;
    private static final int RECENT_WINDOW = 100;
    private static final long HEARTBEAT_TIMEOUT_MS = 60_000;
    private final ConcurrentHashMap<String, ConcurrentHashMap<String, Client>> sessions = new ConcurrentHashMap<>();
    private final RestClient matchClient;
    private final ObjectMapper mapper;

    public MatchSocketHandler(RestClient.Builder builder, ObjectMapper mapper,
                              @Value("${match.service.url:http://localhost:8082}") String matchServiceUrl) {
        this.matchClient = builder.baseUrl(matchServiceUrl).requestFactory(requestFactory()).build();
        this.mapper = mapper;
    }

    @Override public void afterConnectionEstablished(WebSocketSession session) {
        String matchId = parameter(session, "matchId");
        if (matchId == null || matchId.isBlank()) {
            close(session, CloseStatus.BAD_DATA.withReason("matchId is required"));
            return;
        }
        String sinceValue = parameter(session, "since");
        Long since = null;
        if (sinceValue != null) {
            try { since = Long.parseLong(sinceValue); }
            catch (NumberFormatException exception) { close(session, CloseStatus.BAD_DATA.withReason("since must be a number")); return; }
            if (since < 0) { close(session, CloseStatus.BAD_DATA.withReason("since must be zero or greater")); return; }
        }
        Client client = new Client(session, matchId, since == null ? 0 : since);
        session.getAttributes().put("matchId", matchId);
        sessions.computeIfAbsent(matchId, ignored -> new ConcurrentHashMap<>()).put(session.getId(), client);
        Long replaySince = since;
        client.enqueue(() -> replayInitial(client, replaySince));
    }

    @Override public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Object matchId = session.getAttributes().get("matchId");
        if (matchId != null) remove(matchId.toString(), session.getId());
    }

    @Override protected void handlePongMessage(WebSocketSession session, PongMessage message) {
        Client client = client(session);
        if (client != null) client.lastPong.set(System.currentTimeMillis());
    }

    public void broadcast(String matchId, String payload) {
        var clients = sessions.get(matchId);
        if (clients == null) return;
        clients.values().forEach(client -> client.enqueue(() -> deliverWithGapRecovery(client, payload)));
    }

    @Scheduled(fixedDelayString = "${realtime.recovery.interval-ms:1000}")
    public void recoverMissingFinalEvents() {
        sessions.values().forEach(clients -> clients.values().forEach(client -> client.enqueue(() -> {
            if (client.closed) return;
            for (String ball : fetchBalls(client.matchId, client.lastSent)) sendBall(client, ball);
        })));
    }

    @Scheduled(fixedDelayString = "${realtime.heartbeat.interval-ms:20000}")
    public void heartbeat() {
        long now = System.currentTimeMillis();
        sessions.values().forEach(clients -> clients.values().forEach(client -> {
            if (now - client.lastPong.get() > HEARTBEAT_TIMEOUT_MS) {
                disconnect(client);
                return;
            }
            client.enqueue(() -> {
                try { if (client.session.isOpen()) synchronized (client.session) { client.session.sendMessage(new PingMessage()); } }
                catch (IOException exception) { disconnect(client); }
            });
        }));
    }

    private void replayInitial(Client client, Long since) {
        if (client.closed) return;
        List<String> history = fetchBalls(client.matchId, since == null ? 0 : since);
        if (since == null && history.size() > RECENT_WINDOW) history = history.subList(history.size() - RECENT_WINDOW, history.size());
        for (String ball : history) sendBall(client, ball);
    }

    private void deliverWithGapRecovery(Client client, String payload) {
        if (client.closed) return;
        long seq = seq(payload);
        if (seq <= client.lastSent) return;
        if (seq > client.lastSent + 1) {
            for (String missing : fetchBalls(client.matchId, client.lastSent)) sendBall(client, missing);
        }
        if (seq > client.lastSent) sendBall(client, payload);
    }

    private List<String> fetchBalls(String matchId, long since) {
        try {
            JsonNode response = matchClient.get().uri(uri -> uri.path("/api/matches/{id}/balls")
                    .queryParam("since", since).build(matchId)).retrieve().body(JsonNode.class);
            if (response == null || !response.path("balls").isArray()) return List.of();
            List<String> result = new ArrayList<>();
            response.path("balls").forEach(ball -> result.add(ball.toString()));
            return result;
        } catch (RuntimeException exception) {
            return List.of();
        }
    }

    private void sendBall(Client client, String payload) {
        long seq = seq(payload);
        if (seq <= client.lastSent) return;
        if (seq != client.lastSent + 1 && client.lastSent > 0) return;
        try {
            synchronized (client.session) {
                if (!client.session.isOpen()) { disconnect(client); return; }
                client.session.sendMessage(new TextMessage(payload));
                client.lastSent = seq;
            }
        } catch (IOException exception) { disconnect(client); }
    }

    private long seq(String payload) {
        try { return mapper.readTree(payload).path("seq").asLong(-1); }
        catch (IOException exception) { return -1; }
    }

    private Client client(WebSocketSession session) {
        Object matchId = session.getAttributes().get("matchId");
        return matchId == null ? null : sessions.getOrDefault(matchId.toString(), new ConcurrentHashMap<>()).get(session.getId());
    }

    private String parameter(WebSocketSession session, String name) {
        if (session.getUri() == null || session.getUri().getRawQuery() == null) return null;
        for (String pair : session.getUri().getRawQuery().split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2 && parts[0].equals(name)) return java.net.URLDecoder.decode(parts[1], java.nio.charset.StandardCharsets.UTF_8);
        }
        return null;
    }

    private void disconnect(Client client) {
        client.closed = true;
        client.worker.shutdownNow();
        remove(client.matchId, client.session.getId());
        close(client.session, CloseStatus.SESSION_NOT_RELIABLE);
    }

    private void remove(String matchId, String sessionId) {
        sessions.computeIfPresent(matchId, (id, clients) -> {
            Client removed = clients.remove(sessionId);
            if (removed != null) removed.worker.shutdownNow();
            return clients.isEmpty() ? null : clients;
        });
    }

    private void close(WebSocketSession session, CloseStatus status) {
        try { if (session.isOpen()) session.close(status); } catch (IOException ignored) { }
    }

    private org.springframework.http.client.ClientHttpRequestFactory requestFactory() {
        var client = java.net.http.HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var factory = new org.springframework.http.client.JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(3));
        return factory;
    }

    private final class Client {
        private final WebSocketSession session;
        private final String matchId;
        private final ThreadPoolExecutor worker;
        private final AtomicLong lastPong = new AtomicLong(System.currentTimeMillis());
        private volatile long lastSent;
        private volatile boolean closed;
        private Client(WebSocketSession session, String matchId, long since) {
            this.session = session;
            this.matchId = matchId;
            this.lastSent = since;
            this.worker = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS,
                    new ArrayBlockingQueue<>(QUEUE_CAPACITY), task -> {
                        Thread thread = new Thread(task, "ws-" + session.getId());
                        thread.setDaemon(true);
                        return thread;
                    }, (task, executor) -> disconnect(this));
        }
        private void enqueue(Runnable task) {
            if (closed) return;
            try { worker.execute(task); }
            catch (RejectedExecutionException exception) { disconnect(this); }
        }
    }
}
