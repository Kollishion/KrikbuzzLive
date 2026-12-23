package live.krikbuzz.app;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import live.krikbuzz.common.MatchEvent;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

class RedisOutboxPublisherTest {
    @Test void atomicallyDeduplicatesAndPublishesTheBallPayloadByMatch() throws Exception {
        var redis = org.mockito.Mockito.mock(StringRedisTemplate.class);
        when(redis.execute(any(DefaultRedisScript.class), anyList(), any(), any())).thenReturn(2L);
        var publisher = new RedisOutboxPublisher(redis, new ObjectMapper());
        ObjectNode payload = new ObjectMapper().createObjectNode().put("type", "ball").put("matchId", "demo").put("seq", 8);

        publisher.publish("demo", new MatchEvent("demo:8", "demo", "ball", 8, payload));

        org.mockito.ArgumentCaptor<DefaultRedisScript<Long>> script = org.mockito.ArgumentCaptor.forClass(DefaultRedisScript.class);
        verify(redis).execute(script.capture(), eq(List.of("match:event:demo:demo:8")), eq("match:demo"), eq(payload.toString()));
        org.assertj.core.api.Assertions.assertThat(script.getValue().getScriptAsString()).contains("'NX'", "'PUBLISH'");
    }
}
