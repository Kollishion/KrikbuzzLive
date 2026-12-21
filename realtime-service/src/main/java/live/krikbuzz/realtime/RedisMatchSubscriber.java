package live.krikbuzz.realtime;

import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

@Component
public class RedisMatchSubscriber implements MessageListener {
    private final MatchSocketHandler sockets;
    public RedisMatchSubscriber(MatchSocketHandler sockets) { this.sockets = sockets; }
    @Override public void onMessage(Message message, byte[] pattern) {
        String channel = new String(message.getChannel(), java.nio.charset.StandardCharsets.UTF_8);
        String body = new String(message.getBody(), java.nio.charset.StandardCharsets.UTF_8);
        if (channel.startsWith("match:")) sockets.broadcast(channel.substring("match:".length()), body);
    }
}
