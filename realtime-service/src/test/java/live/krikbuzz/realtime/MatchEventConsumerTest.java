package live.krikbuzz.realtime;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

class MatchEventConsumerTest {
    @Test void publishesBallPayloadToItsMatchChannelWithoutChangingItsSequence() throws Exception {
        var redis = org.mockito.Mockito.mock(StringRedisTemplate.class);
        var consumer = new MatchEventConsumer(redis, new ObjectMapper(), "match.events.v1");
        consumer.onEvent("{\"eventId\":\"demo:4\",\"matchId\":\"demo\",\"kind\":\"ball\",\"seq\":4,\"payload\":{\"type\":\"ball\",\"matchId\":\"demo\",\"seq\":4,\"runsOffBat\":6}}");
        org.mockito.ArgumentCaptor<DefaultRedisScript<Long>> script = org.mockito.ArgumentCaptor.forClass(DefaultRedisScript.class);
        verify(redis).execute(script.capture(), org.mockito.ArgumentMatchers.eq(java.util.List.of("realtime:processed:demo:demo:4")),
                org.mockito.ArgumentMatchers.eq("match:demo"), org.mockito.ArgumentMatchers.anyString());
        org.assertj.core.api.Assertions.assertThat(script.getValue().getScriptAsString()).contains("'NX'", "'PUBLISH'");
    }

    @Test void rejectsInvalidBallEnvelopeSoKafkaErrorHandlerCanDeadLetterIt() {
        var redis = org.mockito.Mockito.mock(StringRedisTemplate.class);
        var consumer = new MatchEventConsumer(redis, new ObjectMapper(), "match.events.v1");
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> consumer.onEvent(
                "{\"matchId\":\"demo\",\"kind\":\"ball\",\"seq\":8,\"payload\":{\"type\":\"ball\",\"matchId\":\"demo\",\"seq\":7}}"))
                .isInstanceOf(InvalidMatchEventException.class);
        org.mockito.Mockito.verifyNoMoreInteractions(redis);
    }
}
