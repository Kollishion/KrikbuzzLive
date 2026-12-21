package live.krikbuzz.match;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MatchService {
    private final JdbcTemplate jdbc;
    public MatchService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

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
    public Ball deliver() {
        var state = jdbc.queryForMap("SELECT * FROM match_state WHERE match_id='demo' FOR UPDATE");
        if ((Boolean) state.get("completed")) return null;
        long seq = ((Number) state.get("last_seq")).longValue() + 1;
        int legalBalls = ((Number) state.get("legal_balls")).intValue();
        int over = legalBalls / 6 + 1;
        int ball = legalBalls % 6 + 1;
        int innings = ((Number) state.get("innings")).intValue();
        int cycle = ((Number) state.get("cycle")).intValue();
        String striker = (legalBalls % 2 == 0) ? "A. Sharma" : "R. Khan";
        String nonStriker = (legalBalls % 2 == 0) ? "R. Khan" : "A. Sharma";
        int runs = (int) (seq % 7);
        String extraType = "none";
        int extraRuns = 0;
        boolean legal = true;
        if (seq % 13 == 0) { extraType = "wide"; extraRuns = 1; runs = 0; legal = false; }
        int total = runs + extraRuns;
        int nextRuns = ((Number) state.get("runs")).intValue() + total;
        int nextWickets = ((Number) state.get("wickets")).intValue();
        int nextLegal = legalBalls + (legal ? 1 : 0);
        Integer target = (Integer) state.get("target");
        boolean done = nextWickets >= 10 || nextLegal >= 120 || (innings == 2 && target != null && nextRuns >= target);
        Ball value = new Ball("ball", "demo", cycle, seq, innings, over, ball, legal, striker, nonStriker,
                "S. Iyer", runs, new Ball.Extras(extraType, extraRuns), total, null,
                new Ball.Score(nextRuns, nextWickets, nextLegal / 6 + "." + nextLegal % 6,
                        nextLegal == 0 ? 0d : nextRuns * 6d / nextLegal, target), Instant.now());
        jdbc.update("INSERT INTO balls(match_id,seq,cycle,innings,over_number,ball_number,legal,striker,non_striker,bowler,runs_off_bat,extra_type,extra_runs,total_runs,score_runs,score_wickets,score_overs,run_rate,target,created_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                "demo", seq, cycle, innings, over, ball, legal, striker, nonStriker, "S. Iyer", runs, extraType, extraRuns, total,
                nextRuns, nextWickets, value.score().overs(), value.score().runRate(), target, value.createdAt());
        jdbc.update("UPDATE match_state SET last_seq=?, runs=?, wickets=?, legal_balls=?, completed=? WHERE match_id='demo'",
                seq, nextRuns, nextWickets, nextLegal, done);
        return value;
    }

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
    public static class MatchNotFoundException extends RuntimeException {}
}
