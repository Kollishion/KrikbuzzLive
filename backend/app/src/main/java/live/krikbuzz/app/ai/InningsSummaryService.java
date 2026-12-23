package live.krikbuzz.app.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

@Component
public class InningsSummaryService {
    private static final Pattern NUMBER = Pattern.compile("\\b\\d+\\b");
    private static final Pattern CAPITALIZED = Pattern.compile("\\b[A-Z][a-z]{2,}\\b");
    private static final java.util.Set<String> COMMON_CAPITALIZED = java.util.Set.of("A", "An", "And", "The", "This");
    private final JdbcTemplate jdbc;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final LlmClient llm;
    private final ThreadPoolTaskExecutor executor;

    public InningsSummaryService(JdbcTemplate jdbc, StringRedisTemplate redis, ObjectMapper mapper, LlmClient llm,
                                 @org.springframework.beans.factory.annotation.Qualifier("commentaryExecutor") ThreadPoolTaskExecutor executor) {
        this.jdbc = jdbc; this.redis = redis; this.mapper = mapper; this.llm = llm; this.executor = executor;
    }

    public void onBall(String payload) {
        try {
            JsonNode ball = mapper.readTree(payload);
            if (!inningsEnded(ball)) return;
            executor.execute(() -> summarize(ball, true));
        } catch (RejectedExecutionException exception) {
            try { summarize(mapper.readTree(payload), false); }
            catch (Exception ignored) { }
        } catch (Exception exception) {
            System.getLogger(InningsSummaryService.class.getName()).log(System.Logger.Level.WARNING, "Could not inspect innings end event", exception);
        }
    }

    private void summarize(JsonNode ball, boolean useLlm) {
        try {
            String matchId = ball.path("matchId").asText();
            int cycle = ball.path("cycle").asInt();
            int innings = ball.path("innings").asInt();
            long seq = ball.path("seq").asLong();
            List<String> facts = highlights(matchId, cycle, innings, ball);
            String prompt = "Phrase these three cricket innings facts as exactly three short JSON string highlights. Add no names or numbers.";
            String candidate = useLlm ? llm.complete(prompt, mapper.writeValueAsString(facts)).orElse("") : "";
            List<String> finalHighlights = valid(candidate, facts) ? readHighlights(candidate) : facts;
            var event = mapper.createObjectNode().put("type", "summary").put("ballSeq", seq).put("cycle", cycle).put("innings", innings);
            event.set("highlights", mapper.valueToTree(finalHighlights));
            redis.convertAndSend("match:" + matchId, mapper.writeValueAsString(event));
        } catch (Exception exception) {
            System.getLogger(InningsSummaryService.class.getName()).log(System.Logger.Level.WARNING, "Could not publish innings summary", exception);
        }
    }

    private List<String> highlights(String matchId, int cycle, int innings, JsonNode ball) {
        var scorers = jdbc.query("SELECT striker,SUM(runs_off_bat) AS runs FROM balls WHERE match_id=? AND cycle=? AND innings=? GROUP BY striker ORDER BY runs DESC,striker ASC LIMIT 1",
                (rs, row) -> rs.getString("striker") + " scored " + rs.getInt("runs") + " runs", matchId, cycle, innings);
        String top = scorers.isEmpty() ? "No batter runs were recorded" : scorers.getFirst();
        int fours = count(matchId, cycle, innings, 4);
        int sixes = count(matchId, cycle, innings, 6);
        return buildHighlights(ball.path("score").path("runs").asInt(), ball.path("score").path("wickets").asInt(), top, fours, sixes);
    }

    static List<String> buildHighlights(int runs, int wickets, String topScorerFact, int fours, int sixes) {
        return List.of("The innings ended on " + runs + " runs for " + wickets + " wickets.",
                topScorerFact + ".", "The innings included " + fours + " fours and " + sixes + " sixes.");
    }

    private int count(String matchId, int cycle, int innings, int runs) {
        Integer value = jdbc.queryForObject("SELECT COUNT(*) FROM balls WHERE match_id=? AND cycle=? AND innings=? AND runs_off_bat=?",
                Integer.class, matchId, cycle, innings, runs);
        return value == null ? 0 : value;
    }

    private static boolean inningsEnded(JsonNode ball) {
        JsonNode score = ball.path("score");
        return score.path("wickets").asInt() >= 10 || "20.0".equals(score.path("overs").asText())
                || (ball.path("innings").asInt() == 2 && !score.path("target").isNull()
                    && score.path("runs").asInt() >= score.path("target").asInt());
    }

    private boolean valid(String candidate, List<String> facts) {
        List<String> output = readHighlights(candidate);
        if (output.size() != 3) return false;
        String source = String.join(" ", facts);
        for (String line : output) {
            if (line.isBlank() || line.contains("\n")) return false;
            Matcher numbers = NUMBER.matcher(line);
            while (numbers.find()) if (!source.matches("(?s).*\\b" + Pattern.quote(numbers.group()) + "\\b.*")) return false;
            Matcher names = CAPITALIZED.matcher(line);
            while (names.find()) if (!source.contains(names.group()) && !COMMON_CAPITALIZED.contains(names.group())) return false;
        }
        return true;
    }

    private List<String> readHighlights(String value) {
        try {
            JsonNode array = mapper.readTree(value);
            if (!array.isArray()) return List.of();
            List<String> result = new ArrayList<>();
            array.forEach(item -> { if (item.isTextual()) result.add(item.asText()); });
            return result;
        } catch (Exception exception) { return List.of(); }
    }
}
