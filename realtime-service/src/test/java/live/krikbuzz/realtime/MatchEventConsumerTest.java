package live.krikbuzz.realtime;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class MatchEventConsumerTest {
    @Test void publishesBallPayloadToItsMatchChannelWithoutChangingItsSequence() throws Exception {
        var redis = org.mockito.Mockito.mock(StringRedisTemplate.class);
        var values = org.mockito.Mockito.mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent("realtime:processed:demo:demo:4", "1")).thenReturn(true);
        var consumer = new MatchEventConsumer(redis, new ObjectMapper(), "match.events.v1");
        consumer.onEvent("{\"eventId\":\"demo:4\",\"matchId\":\"demo\",\"kind\":\"ball\",\"seq\":4,\"payload\":{\"type\":\"ball\",\"matchId\":\"demo\",\"seq\":4,\"runsOffBat\":6}}");
        verify(redis).convertAndSend("match:demo", "{\"type\":\"ball\",\"matchId\":\"demo\",\"seq\":4,\"runsOffBat\":6}");
    }

    @Test void skipsAlreadyProcessedEventIds() throws Exception {
        var redis = org.mockito.Mockito.mock(StringRedisTemplate.class);
        var values = org.mockito.Mockito.mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent("realtime:processed:demo:demo:4", "1")).thenReturn(false);
        var consumer = new MatchEventConsumer(redis, new ObjectMapper(), "match.events.v1");
        consumer.onEvent("{\"eventId\":\"demo:4\",\"matchId\":\"demo\",\"kind\":\"ball\",\"seq\":4,\"payload\":{\"type\":\"ball\",\"matchId\":\"demo\",\"seq\":4}}");
        verify(values).setIfAbsent("realtime:processed:demo:demo:4", "1");
        org.mockito.Mockito.verify(redis, org.mockito.Mockito.never()).convertAndSend(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
    }

    @Test void rejectsInvalidBallEnvelopeSoKafkaErrorHandlerCanDeadLetterIt() {
        var redis = org.mockito.Mockito.mock(StringRedisTemplate.class);
        var consumer = new MatchEventConsumer(redis, new ObjectMapper(), "match.events.v1");
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> consumer.onEvent(
                "{\"matchId\":\"demo\",\"kind\":\"ball\",\"seq\":8,\"payload\":{\"type\":\"ball\",\"matchId\":\"demo\",\"seq\":7}}"))
                .isInstanceOf(InvalidMatchEventException.class);
        verifyNoMoreInteractions(redis);
    }
}
