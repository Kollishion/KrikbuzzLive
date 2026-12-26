package live.krikbuzz.app.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Locale;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AskService {
	private final JdbcTemplate jdbc;
	private final LlmClient llm;
	private final ObjectMapper mapper;
	public AskService(JdbcTemplate jdbc, LlmClient llm, ObjectMapper mapper) { this.jdbc = jdbc; this.llm = llm; this.mapper = mapper; }

	public String answer(String matchId, String question) {
		Map<String, Object> state;
		try { state = jdbc.queryForMap("SELECT cycle,innings,runs,wickets,legal_balls,target FROM match_state WHERE match_id=?", matchId); }
		catch (org.springframework.dao.EmptyResultDataAccessException exception) { throw new AskException(404, "match_not_found", "Match was not found"); }
		int cycle = ((Number) state.get("cycle")).intValue();
		int innings = ((Number) state.get("innings")).intValue();
		String intent = intent(question);
		String context = "Current cycle " + cycle + ", innings " + innings + ". ";
		return switch (intent) {
			case "SCORE" -> {
	Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM balls WHERE match_id=? AND cycle=? AND innings=?", Integer.class, matchId, cycle, innings);
	yield count == null || count == 0 ? "There is no stored ball data for this innings." : context + "The score is " + state.get("runs") + "/" + state.get("wickets") + " after " + ((Number) state.get("legal_balls")).intValue() / 6 + "." + ((Number) state.get("legal_balls")).intValue() % 6 + " overs.";
			}
			case "TOP_SCORER" -> topScorer(matchId, cycle, innings, context);
			case "BEST_BOWLER" -> bestBowler(matchId, cycle, innings, context);
			case "LAST_OVER" -> lastOver(matchId, cycle, innings, context);
			case "REQUIRED_RATE" -> requiredRate(state, context);
			case "FALL_OF_WICKETS" -> fallOfWickets(matchId, cycle, innings, context);
			case "BOUNDARIES" -> boundaries(matchId, cycle, innings, context);
			case "SUMMARY" -> summary(matchId, cycle, innings, state, context);
default -> "I can answer questions about stored scores, batters, bowlers, overs, wickets, required rate, and boundaries.";
		};
	}

	private String intent(String question) {
		String prompt = "Map this question to one intent: SCORE, TOP_SCORER, BEST_BOWLER, LAST_OVER, REQUIRED_RATE, FALL_OF_WICKETS, BOUNDARIES, UNSUPPORTED. Return JSON with the intent only.";
		try {
			String result = llm.complete(prompt, question).orElse("");
			JsonNode intent = mapper.readTree(result).path("intent");
			if (intent.isTextual() && validIntent(intent.asText())) return intent.asText();
		} catch (Exception ignored) { }
		return keywordIntent(question);
	}
	private String summary(String match, int cycle, int innings, Map<String, Object> state, String context) {
		int balls = ((Number) state.get("legal_balls")).intValue();
		return context + "The score is " + state.get("runs") + "/" + state.get("wickets") + " after " + balls / 6 + "." + balls % 6 + " overs. "
			+ topScorer(match, cycle, innings, "").strip() + " "
			+ bestBowler(match, cycle, innings, "") + " "
			+ boundaries(match, cycle, innings, "");
	}

	private static boolean validIntent(String value) {
		return java.util.Set.of("SCORE", "TOP_SCORER", "BEST_BOWLER", "LAST_OVER", "REQUIRED_RATE", "FALL_OF_WICKETS", "BOUNDARIES", "SUMMARY", "UNSUPPORTED").contains(value);
	}
	private static String keywordIntent(String question) {
		String q = question.toLowerCase(Locale.ROOT);
		if (q.contains("summar") || q.contains("recap")) return "SUMMARY";
		if (q.contains("top scorer") || q.contains("most runs") || q.contains("scored the most")) return "TOP_SCORER";
		if (q.contains("best bowler") || q.contains("most wickets")) return "BEST_BOWLER";
		if (q.contains("last over")) return "LAST_OVER";
		if (q.contains("required rate") || q.contains("required run rate")) return "REQUIRED_RATE";
		if (q.contains("fall of wickets") || q.contains("wickets fell")) return "FALL_OF_WICKETS";
		if (q.contains("boundar") || q.contains("fours") || q.contains("sixes")) return "BOUNDARIES";
		if (q.contains("score") || q.contains("runs") || q.contains("overs")) return "SCORE";
		return "UNSUPPORTED";
	}

	private String topScorer(String match, int cycle, int innings, String context) {
		var rows = jdbc.query("SELECT striker,SUM(runs_off_bat) AS runs FROM balls WHERE match_id=? AND cycle=? AND innings=? GROUP BY striker ORDER BY runs DESC,striker ASC LIMIT 1",
				(rs, row) -> new String[]{rs.getString("striker"), rs.getString("runs")}, match, cycle, innings);
		return rows.isEmpty() ? "There is no stored batter data for this innings." : context + rows.getFirst()[0] + " is top scorer with " + rows.getFirst()[1] + " runs. ";
	}

	private String bestBowler(String match, int cycle, int innings, String context) {
		var rows = jdbc.query("SELECT bowler,SUM(CASE WHEN wicket_kind IS NOT NULL AND wicket_kind<>'run_out' THEN 1 ELSE 0 END) AS wickets,SUM(total_runs) AS conceded "
				+ "FROM balls WHERE match_id=? AND cycle=? AND innings=? GROUP BY bowler ORDER BY wickets DESC,conceded ASC,bowler ASC LIMIT 1",
				(rs, row) -> new Object[]{rs.getString("bowler"), rs.getInt("wickets"), rs.getInt("conceded")}, match, cycle, innings);
		return rows.isEmpty() ? "There is no stored bowling data for this innings." : context + rows.getFirst()[0] + " leads the bowling figures with " + rows.getFirst()[1] + "/" + rows.getFirst()[2] + ".";
	}

	private String lastOver(String match, int cycle, int innings, String context) {
		var rows = jdbc.query("SELECT over_number,SUM(total_runs) AS runs FROM balls WHERE match_id=? AND cycle=? AND innings=? GROUP BY over_number ORDER BY over_number DESC LIMIT 1",
				(rs, row) -> new int[]{rs.getInt("over_number"), rs.getInt("runs")}, match, cycle, innings);
		return rows.isEmpty() ? "No over has been recorded in this innings." : context + "Over " + rows.getFirst()[0] + " has " + rows.getFirst()[1] + " runs.";
	}

	private static String requiredRate(Map<String, Object> state, String context) {
		if (state.get("target") == null || ((Number) state.get("innings")).intValue() != 2) return "A required rate is available only during the second innings chase.";
		int runsNeeded = Math.max(0, ((Number) state.get("target")).intValue() - ((Number) state.get("runs")).intValue());
		int ballsRemaining = Math.max(0, 120 - ((Number) state.get("legal_balls")).intValue());
		if (ballsRemaining == 0) return context + runsNeeded + " runs are required with no legal balls remaining.";
		return context + "The required rate is " + String.format(Locale.ROOT, "%.2f", runsNeeded * 6.0 / ballsRemaining) + " runs per over.";
	}

	private String fallOfWickets(String match, int cycle, int innings, String context) {
		var rows = jdbc.query("SELECT player_out,score_runs FROM balls WHERE match_id=? AND cycle=? AND innings=? AND wicket_kind IS NOT NULL ORDER BY seq",
				(rs, row) -> rs.getString("player_out") + " at " + rs.getInt("score_runs"), match, cycle, innings);
		return rows.isEmpty() ? "No wickets have fallen in this innings." : context + "Wickets fell: " + String.join(", ", rows) + ".";
	}

	private String boundaries(String match, int cycle, int innings, String context) {
		Integer fours = jdbc.queryForObject("SELECT COUNT(*) FROM balls WHERE match_id=? AND cycle=? AND innings=? AND runs_off_bat=4", Integer.class, match, cycle, innings);
		Integer sixes = jdbc.queryForObject("SELECT COUNT(*) FROM balls WHERE match_id=? AND cycle=? AND innings=? AND runs_off_bat=6", Integer.class, match, cycle, innings);
		return context + "The innings has " + fours + " fours and " + sixes + " sixes.";
	}
}
