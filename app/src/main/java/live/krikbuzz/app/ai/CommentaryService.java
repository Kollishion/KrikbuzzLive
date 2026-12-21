package live.krikbuzz.app.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.RejectedExecutionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import live.krikbuzz.realtime.RealtimeEventObserver;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

@Component
public class CommentaryService implements RealtimeEventObserver {
    private static final Pattern NUMBER = Pattern.compile("\\b\\d+\\b");
    private static final Pattern NUMBER_WORD = Pattern.compile("\\b(zero|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|thirteen|fourteen|fifteen|sixteen|seventeen|eighteen|nineteen|twenty)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PLAYER_NAME = Pattern.compile("\\b[A-Z]\\.\\s*[A-Z][a-z]+\\b");
    private static final Pattern CAPITALIZED = Pattern.compile("\\b[A-Z][a-z]{2,}\\b");
    private static final Set<String> COMMON_CAPITALIZED = Set.of("A", "An", "And", "Ball", "Great", "Here", "That", "The", "This", "What", "Wow");
    private final ObjectMapper mapper;
    private final JdbcTemplate jdbc;
    private final StringRedisTemplate redis;
    private final LlmClient llm;
    private final ThreadPoolTaskExecutor executor;
    private final InningsSummaryService summaries;

    public CommentaryService(ObjectMapper mapper, JdbcTemplate jdbc, StringRedisTemplate redis, LlmClient llm,
                             @org.springframework.beans.factory.annotation.Qualifier("commentaryExecutor") ThreadPoolTaskExecutor executor,
                             InningsSummaryService summaries) {
        this.mapper = mapper; this.jdbc = jdbc; this.redis = redis; this.llm = llm; this.executor = executor; this.summaries = summaries;
    }

    @Override public void onBall(String payload) {
        try { executor.execute(() -> generate(payload)); }
        catch (RejectedExecutionException exception) { publishFallback(payload); }
        summaries.onBall(payload);
    }

    public void generate(String payload) {
        generate(payload, true);
    }

    private void generate(String payload, boolean useLlm) {
        try {
            JsonNode ball = mapper.readTree(payload);
            String matchId = ball.path("matchId").asText();
            long seq = ball.path("seq").asLong(-1);
            if (matchId.isBlank() || seq < 0 || alreadyGenerated(matchId, seq)) return;
            String candidate = useLlm ? llm.complete("Write one concise cricket commentary line using only the supplied JSON. Do not add names or numbers.", payload)
                    .orElseGet(() -> fallback(ball)) : fallback(ball);
            String text = grounded(candidate, payload) ? candidate.replaceAll("\\s+", " ").strip() : fallback(ball);
            jdbc.update("INSERT INTO ai_commentary(match_id,seq,text,created_at) VALUES(?,?,?,?)", matchId, seq, text, Timestamp.from(Instant.now()));
            var event = mapper.createObjectNode().put("type", "commentary").put("ballSeq", seq).put("text", text);
            redis.convertAndSend("match:" + matchId, mapper.writeValueAsString(event));
        } catch (Exception exception) {
            System.getLogger(CommentaryService.class.getName()).log(System.Logger.Level.WARNING, "Could not generate ball commentary", exception);
        }
    }

    private void publishFallback(String payload) {
        try {
            JsonNode ball = mapper.readTree(payload);
            generate(mapper.writeValueAsString(ball), false);
        } catch (Exception exception) {
            System.getLogger(CommentaryService.class.getName()).log(System.Logger.Level.WARNING, "Could not enqueue commentary fallback", exception);
        }
    }

    private boolean alreadyGenerated(String matchId, long seq) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM ai_commentary WHERE match_id=? AND seq=?)", Boolean.class, matchId, seq));
    }

    private boolean grounded(String candidate, String payload) {
        if (candidate.isBlank() || candidate.contains("\n") || candidate.length() > 240) return false;
        Set<String> sourceNumbers = new HashSet<>();
        Matcher source = NUMBER.matcher(payload);
        while (source.find()) sourceNumbers.add(source.group());
        Matcher output = NUMBER.matcher(candidate);
        while (output.find()) if (!sourceNumbers.contains(output.group())) return false;
        Matcher words = NUMBER_WORD.matcher(candidate);
        while (words.find()) if (!sourceNumbers.contains(Integer.toString(number(words.group().toLowerCase(java.util.Locale.ROOT))))) return false;
        Matcher names = PLAYER_NAME.matcher(candidate);
        while (names.find()) if (!payload.contains(names.group())) return false;
        Matcher capitalized = CAPITALIZED.matcher(candidate);
        while (capitalized.find()) if (!payload.contains(capitalized.group()) && !COMMON_CAPITALIZED.contains(capitalized.group())) return false;
        return true;
    }

    private static int number(String word) {
        List<String> values = List.of("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
                "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen", "twenty");
        return values.indexOf(word);
    }

    private static String fallback(JsonNode ball) {
        int runs = ball.path("totalRuns").asInt();
        return "Ball " + ball.path("over").asInt() + "." + ball.path("ball").asInt() + ": " + runs + (runs == 1 ? " run" : " runs") + " added.";
    }
}
