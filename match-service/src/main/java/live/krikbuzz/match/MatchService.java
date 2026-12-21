package live.krikbuzz.match;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import live.krikbuzz.common.MatchEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MatchService {
    private static final List<String> BATTERS = List.of("A. Sharma", "R. Khan", "V. Patel", "S. Das", "M. Ali", "K. Rao", "T. Singh", "P. Nair", "D. Roy", "J. Shah", "L. Kumar");
    private static final List<String> BOWLERS = List.of("S. Iyer", "N. Verma", "A. Khan", "R. Singh", "M. Joshi");
    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    public MatchService(JdbcTemplate jdbc, ObjectMapper objectMapper) { this.jdbc = jdbc; this.objectMapper = objectMapper; }

    public List<Map<String, Object>> matches() {
        return jdbc.query("SELECT match_id, home_team, away_team, runs, wickets, legal_balls, innings, cycle, completed FROM match_state ORDER BY match_id",
                (rs, row) -> Map.of("id", rs.getString("match_id"), "homeTeam", rs.getString("home_team"), "awayTeam", rs.getString("away_team"),
                        "runs", rs.getInt("runs"), "wickets", rs.getInt("wickets"), "overs", rs.getInt("legal_balls") / 6 + "." + rs.getInt("legal_balls") % 6,
                        "innings", rs.getInt("innings"), "cycle", rs.getInt("cycle"), "completed", rs.getBoolean("completed")));
    }

    public List<Ball> balls(String id, long since) {
        if (!exists(id)) throw new MatchNotFoundException();
        return jdbc.query("SELECT * FROM balls WHERE match_id=? AND seq>? ORDER BY seq", this::mapBall, id, since);
    }
    private boolean exists(String id) { return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM match_state WHERE match_id=?)", Boolean.class, id)); }

    @Transactional
    public Ball deliver() { return deliver(false); }

    @Transactional
    public Ball deliver(boolean manual) {
        var state = jdbc.queryForMap("SELECT * FROM match_state WHERE match_id='demo' FOR UPDATE");
        if ((Boolean) state.get("completed") || (!manual && (Boolean) state.get("simulator_paused"))) return null;
        long seq = ((Number) state.get("last_seq")).longValue() + 1;
        int legalBalls = ((Number) state.get("legal_balls")).intValue();
        int over = legalBalls / 6 + 1;
        int ballNumber = jdbc.queryForObject("SELECT COUNT(*) + 1 FROM balls WHERE match_id='demo' AND cycle=? AND innings=? AND over_number=?", Integer.class,
                ((Number) state.get("cycle")).intValue(), ((Number) state.get("innings")).intValue(), over);
        int innings = ((Number) state.get("innings")).intValue();
        int cycle = ((Number) state.get("cycle")).intValue();
        String striker = (String) state.get("striker");
        String nonStriker = (String) state.get("non_striker");
        String bowler = BOWLERS.get((over - 1) % BOWLERS.size());
        Delivery delivery = generatedDelivery(seq, striker);
        int runs = delivery.runsOffBat();
        String extraType = delivery.extraType();
        int extraRuns = delivery.extraRuns();
        boolean legal = delivery.legal();
        int total = runs + extraRuns;
        int strikeRuns = switch (extraType) {
            case "wide" -> Math.max(0, extraRuns - 1);
            case "no_ball" -> runs + Math.max(0, extraRuns - 1);
            case "bye", "leg_bye" -> extraRuns;
            default -> runs;
        };
        int nextRuns = ((Number) state.get("runs")).intValue() + total;
        int nextWickets = ((Number) state.get("wickets")).intValue() + (delivery.wicket() == null ? 0 : 1);
        int nextLegal = legalBalls + (legal ? 1 : 0);
        Integer target = state.get("target") == null ? null : ((Number) state.get("target")).intValue();
        boolean inningsOver = nextWickets >= 10 || nextLegal >= 120 || (innings == 2 && target != null && nextRuns >= target);
        Ball value = new Ball("ball", "demo", cycle, seq, innings, over, ballNumber, legal, striker, nonStriker, bowler, runs,
                new Ball.Extras(extraType, extraRuns), total, delivery.wicket(),
                new Ball.Score(nextRuns, nextWickets, nextLegal / 6 + "." + nextLegal % 6,
                        nextLegal == 0 ? 0d : nextRuns * 6d / nextLegal, target), Instant.now());
        jdbc.update("INSERT INTO balls(match_id,seq,cycle,innings,over_number,ball_number,legal,striker,non_striker,bowler,runs_off_bat,extra_type,extra_runs,total_runs,wicket_kind,player_out,fielder,score_runs,score_wickets,score_overs,run_rate,target,created_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                "demo", seq, cycle, innings, over, ballNumber, legal, striker, nonStriker, bowler, runs, extraType, extraRuns, total,
                delivery.wicket() == null ? null : delivery.wicket().kind(), delivery.wicket() == null ? null : delivery.wicket().playerOut(),
                delivery.wicket() == null ? null : delivery.wicket().fielder(), nextRuns, nextWickets, value.score().overs(), value.score().runRate(), target,
                Timestamp.from(value.createdAt()));
        MatchEvent event = new MatchEvent("demo:" + seq, "demo", "ball", seq, objectMapper.valueToTree(value));
        try {
            jdbc.update("INSERT INTO match_outbox(match_id,seq,event_id,event_kind,payload,created_at) VALUES(?,?,?,?,?,?)",
                    event.matchId(), event.seq(), event.eventId(), event.kind(), objectMapper.writeValueAsString(event), Timestamp.from(value.createdAt()));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize persisted match event", e);
        }
        advanceState(state, innings, cycle, nextRuns, nextWickets, nextLegal, inningsOver, strikeRuns, legal, delivery.wicket() != null, seq);
        return value;
    }

    private void advanceState(Map<String, Object> state, int innings, int cycle, int nextRuns, int nextWickets, int nextLegal,
                              boolean inningsOver, int strikeRuns, boolean legal, boolean wicket, long seq) {
        String striker = (String) state.get("striker"), nonStriker = (String) state.get("non_striker");
        if ((strikeRuns & 1) == 1) { String swap = striker; striker = nonStriker; nonStriker = swap; }
        if (legal && nextLegal % 6 == 0) { String swap = striker; striker = nonStriker; nonStriker = swap; }
        int nextInnings = innings, nextCycle = cycle;
        Integer target = state.get("target") == null ? null : ((Number) state.get("target")).intValue();
        boolean completed = false;
        if (inningsOver && innings == 1) {
            nextInnings = 2;
            target = nextRuns + 1;
            nextRuns = 0; nextWickets = 0; nextLegal = 0;
            striker = "A. Sharma"; nonStriker = "R. Khan";
        } else if (inningsOver) {
            nextCycle = cycle + 1;
            nextInnings = 1;
            target = null;
            nextRuns = 0; nextWickets = 0; nextLegal = 0;
            striker = "A. Sharma"; nonStriker = "R. Khan";
        } else if (wicket) {
            striker = BATTERS.get(Math.min(nextWickets + 1, BATTERS.size() - 1));
        }
        jdbc.update("UPDATE match_state SET last_seq=?, cycle=?, innings=?, runs=?, wickets=?, legal_balls=?, target=?, completed=?, striker=?, non_striker=? WHERE match_id='demo'",
                seq, nextCycle, nextInnings, nextRuns, nextWickets, nextLegal, target, completed, striker, nonStriker);
    }

    private Delivery generatedDelivery(long seq, String striker) {
        if (seq % 13 == 0) return new Delivery(0, "wide", 1, false, null);
        if (seq % 17 == 0) return new Delivery(0, "no_ball", 1, false, new Ball.Wicket("run_out", striker, "S. Iyer"));
        int[] outcomes = {0, 1, 0, 2, 1, 4, 0, 1, 6, 0, 2};
        int batterRuns = outcomes[(int) ((seq - 1) % outcomes.length)];
        Ball.Wicket wicket = seq % 11 == 0 ? new Ball.Wicket("bowled", striker, null) : null;
        if (seq % 19 == 0) return new Delivery(0, "bye", 1, true, wicket);
        return new Delivery(batterRuns, "none", 0, true, wicket);
    }
    private record Delivery(int runsOffBat, String extraType, int extraRuns, boolean legal, Ball.Wicket wicket) {}

    private Ball mapBall(ResultSet rs, int row) throws SQLException {
        int targetValue = rs.getInt("target"); Integer target = rs.wasNull() ? null : targetValue;
        String kind = rs.getString("wicket_kind");
        Ball.Wicket wicket = kind == null ? null : new Ball.Wicket(kind, rs.getString("player_out"), rs.getString("fielder"));
        return new Ball("ball", rs.getString("match_id"), rs.getInt("cycle"), rs.getLong("seq"), rs.getInt("innings"),
                rs.getInt("over_number"), rs.getInt("ball_number"), rs.getBoolean("legal"), rs.getString("striker"),
                rs.getString("non_striker"), rs.getString("bowler"), rs.getInt("runs_off_bat"),
                new Ball.Extras(rs.getString("extra_type"), rs.getInt("extra_runs")), rs.getInt("total_runs"), wicket,
                new Ball.Score(rs.getInt("score_runs"), rs.getInt("score_wickets"), rs.getString("score_overs"), rs.getDouble("run_rate"), target),
                rs.getTimestamp("created_at").toInstant());
    }
    public void setPaused(boolean paused) { jdbc.update("UPDATE match_state SET simulator_paused=? WHERE match_id='demo'", paused); }
    public static class MatchNotFoundException extends RuntimeException {}
}
