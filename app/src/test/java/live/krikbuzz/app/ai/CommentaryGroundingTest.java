package live.krikbuzz.app.ai;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

class CommentaryGroundingTest {
    @Test void rejectsAnInventedNumberAndPublishesTheDataOnlyFallback() throws Exception {
        var mapper = new ObjectMapper();
        var jdbc = org.mockito.Mockito.mock(JdbcTemplate.class);
        var redis = org.mockito.Mockito.mock(StringRedisTemplate.class);
        var llm = org.mockito.Mockito.mock(LlmClient.class);
        var summaries = org.mockito.Mockito.mock(InningsSummaryService.class);
        var executor = org.mockito.Mockito.mock(ThreadPoolTaskExecutor.class);
        when(jdbc.queryForObject(anyString(), eq(Boolean.class), eq("demo"), eq(1L))).thenReturn(false);
        when(jdbc.update(anyString(), any(), any(), any(), any())).thenReturn(1);
        when(llm.complete(anyString(), anyString())).thenReturn(Optional.of("A. Sharma smashes 999 runs!"));
        var commentary = new CommentaryService(mapper, jdbc, redis, llm, executor, summaries);
        String ball = "{\"type\":\"ball\",\"matchId\":\"demo\",\"seq\":1,\"over\":1,\"ball\":1,\"striker\":\"A. Sharma\",\"totalRuns\":4,\"score\":{\"runs\":4,\"wickets\":0,\"overs\":\"0.1\"}}";

        commentary.generate(ball);

        org.mockito.ArgumentCaptor<String> payload = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(redis).convertAndSend(eq("match:demo"), payload.capture());
        org.assertj.core.api.Assertions.assertThat(mapper.readTree(payload.getValue()).path("text").asText()).isEqualTo("Ball 1.1: 4 runs added.");
    }
}
