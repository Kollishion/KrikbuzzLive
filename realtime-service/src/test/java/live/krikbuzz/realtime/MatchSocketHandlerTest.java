package live.krikbuzz.realtime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeUnit;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

class MatchSocketHandlerTest {
    private HttpServer history;
    private MatchSocketHandler handler;
    private volatile String historyResponse;
    private volatile CountDownLatch historyEntered;
    private volatile CountDownLatch allowHistory;

    @BeforeEach void startHistoryServer() throws Exception {
        history = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        history.createContext("/api/matches/demo/balls", exchange -> {
            CountDownLatch entered = historyEntered;
            CountDownLatch release = allowHistory;
            if (entered != null && release != null) {
                entered.countDown();
                try { release.await(2, TimeUnit.SECONDS); }
                catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
            }
            byte[] body = historyResponse.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        history.setExecutor(Runnable::run);
        history.start();
        handler = new MatchSocketHandler(org.springframework.web.client.RestClient.builder(), new ObjectMapper(),
                "http://127.0.0.1:" + history.getAddress().getPort());
    }

    @AfterEach void stopHistoryServer() { history.stop(0); }

    @Test void initialHistoryThenLiveDuplicateIsSentOnce() throws Exception {
        historyResponse = response(ball(1));
        List<String> sent = connect("/ws?matchId=demo&since=0");
        Awaitility.await().atMost(2, TimeUnit.SECONDS).until(() -> sent.size() == 1);
        historyResponse = response(ball(2));
        handler.broadcast("demo", ball(2));
        Awaitility.await().atMost(2, TimeUnit.SECONDS).until(() -> sent.size() == 2);
        org.assertj.core.api.Assertions.assertThat(sent).extracting(this::seq).containsExactly(1L, 2L);
    }

    @Test void fillsMissingSequencesBeforeSendingLiveBall() throws Exception {
        historyResponse = response(ball(1));
        List<String> sent = connect("/ws?matchId=demo&since=0");
        Awaitility.await().atMost(2, TimeUnit.SECONDS).until(() -> sent.size() == 1);
        historyResponse = response(ball(2));
        handler.broadcast("demo", ball(3));
        Awaitility.await().atMost(2, TimeUnit.SECONDS).until(() -> sent.size() == 3);
        org.assertj.core.api.Assertions.assertThat(sent).extracting(this::seq).containsExactly(1L, 2L, 3L);
    }

    @Test void absentSinceKeepsOnlyTheDocumentedRecentWindow() throws Exception {
        List<String> balls = new ArrayList<>();
        for (int seq = 1; seq <= 101; seq++) balls.add(ball(seq));
        historyResponse = response(balls.toArray(String[]::new));
        List<String> sent = connect("/ws?matchId=demo");
        Awaitility.await().atMost(3, TimeUnit.SECONDS).until(() -> sent.size() == 100);
        org.assertj.core.api.Assertions.assertThat(seq(sent.getFirst())).isEqualTo(2);
        org.assertj.core.api.Assertions.assertThat(seq(sent.getLast())).isEqualTo(101);
    }

    @Test void buffersAnEventArrivingWhileReconnectHistoryIsLoading() throws Exception {
        historyResponse = response(ball(1));
        historyEntered = new CountDownLatch(1);
        allowHistory = new CountDownLatch(1);
        List<String> sent = connect("/ws?matchId=demo&since=0");
        org.assertj.core.api.Assertions.assertThat(historyEntered.await(1, TimeUnit.SECONDS)).isTrue();
        handler.broadcast("demo", ball(2));
        allowHistory.countDown();
        Awaitility.await().atMost(2, TimeUnit.SECONDS).until(() -> sent.size() == 2);
        org.assertj.core.api.Assertions.assertThat(sent).extracting(this::seq).containsExactly(1L, 2L);
    }

    private List<String> connect(String uri) throws Exception {
        var session = org.mockito.Mockito.mock(WebSocketSession.class);
        var messages = new CopyOnWriteArrayList<String>();
        when(session.getUri()).thenReturn(java.net.URI.create("http://localhost" + uri));
        when(session.getId()).thenReturn("client-" + System.nanoTime());
        when(session.getAttributes()).thenReturn(new HashMap<>());
        when(session.isOpen()).thenReturn(true);
        doAnswer(invocation -> { messages.add(((TextMessage) invocation.getArgument(0)).getPayload()); return null; })
                .when(session).sendMessage(any());
        handler.afterConnectionEstablished(session);
        return messages;
    }

    private String response(String... balls) { return "{\"balls\":[" + String.join(",", balls) + "]}"; }
    private String ball(long seq) { return "{\"type\":\"ball\",\"matchId\":\"demo\",\"seq\":" + seq + "}"; }
    private long seq(String value) { try { return new ObjectMapper().readTree(value).path("seq").asLong(); } catch (Exception exception) { throw new AssertionError(exception); } }
}
