package live.krikbuzz.realtime;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class RedisMatchSubscriber implements MessageListener {
    private final MatchSocketHandler sockets;
    private final ObjectProvider<RealtimeEventObserver> observers;
    private final ObjectMapper mapper;
    public RedisMatchSubscriber(MatchSocketHandler sockets, ObjectProvider<RealtimeEventObserver> observers, ObjectMapper mapper) {
        this.sockets = sockets; this.observers = observers; this.mapper = mapper;
    }
    @Override public void onMessage(Message message, byte[] pattern) {
        String channel = new String(message.getChannel(), java.nio.charset.StandardCharsets.UTF_8);
        String body = new String(message.getBody(), java.nio.charset.StandardCharsets.UTF_8);
        if (channel.startsWith("match:")) {
            sockets.broadcast(channel.substring("match:".length()), body);
            try {
                if ("ball".equals(mapper.readTree(body).path("type").asText())) {
                    observers.orderedStream().forEach(observer -> observer.onBall(body));
                }
            } catch (Exception exception) {
                System.getLogger(RedisMatchSubscriber.class.getName()).log(System.Logger.Level.WARNING, "Ignoring invalid realtime payload", exception);
            }
        }
    }
}
