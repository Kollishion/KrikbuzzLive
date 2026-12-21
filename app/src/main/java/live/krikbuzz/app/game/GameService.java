package live.krikbuzz.app.game;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import live.krikbuzz.auth.User;
import live.krikbuzz.auth.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GameService {
    private final JdbcTemplate jdbc;
    private final UserRepository users;

    public GameService(JdbcTemplate jdbc, UserRepository users) {
        this.jdbc = jdbc;
        this.users = users;
    }

    @Transactional
    public PredictionReceipt predict(String matchId, UUID userId, int innings, int over, String bucket) {
        User user = users.findById(userId).orElseThrow(() -> new GameException(401, "unauthorized", "Account no longer exists"));
        Map<String, Object> state;
        try { state = jdbc.queryForMap("SELECT cycle, innings, legal_balls, completed FROM match_state WHERE match_id=? FOR UPDATE", matchId); }
        catch (org.springframework.dao.EmptyResultDataAccessException exception) { throw new GameException(404, "match_not_found", "Match was not found"); }
        int cycle = ((Number) state.get("cycle")).intValue();
        int currentInnings = ((Number) state.get("innings")).intValue();
        int openOver = ((Number) state.get("legal_balls")).intValue() / 6 + 1;
        if (innings != currentInnings || over != openOver || Boolean.TRUE.equals(state.get("completed"))) {
            throw new GameException(409, "prediction_locked", "Predictions are closed for this over");
        }
        Integer started = jdbc.queryForObject("SELECT COUNT(*) FROM balls WHERE match_id=? AND cycle=? AND innings=? AND over_number=?",
                Integer.class, matchId, cycle, innings, over);
        if (started != null && started > 0) throw new GameException(409, "prediction_locked", "This over has already started");
        if (!List.of("0-5", "6-10", "11+").contains(bucket)) throw new GameException(400, "validation_error", "Bucket must be 0-5, 6-10, or 11+");
        UUID id = UUID.randomUUID();
        try {
            jdbc.update("INSERT INTO predictions(id,user_id,user_name,match_id,cycle,innings,over_number,bucket,created_at) VALUES(?,?,?,?,?,?,?,?,?)",
                    id, userId, user.getName(), matchId, cycle, innings, over, bucket, Timestamp.from(Instant.now()));
        } catch (org.springframework.dao.DuplicateKeyException exception) {
            throw new GameException(409, "duplicate_prediction", "You already predicted this over");
        }
        return new PredictionReceipt(id.toString(), matchId, cycle, innings, over, bucket);
    }

    public List<LeaderboardEntry> leaderboard(String matchId) {
        if (!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM match_state WHERE match_id=?)", Boolean.class, matchId))) {
            throw new GameException(404, "match_not_found", "Match was not found");
        }
        return jdbc.query("SELECT user_id,user_name,total_points,achieved_at FROM leaderboard_totals WHERE match_id=? "
                        + "ORDER BY total_points DESC,achieved_at ASC,user_id ASC",
                (rs, row) -> new LeaderboardEntry(rs.getString("user_id"), rs.getString("user_name"), rs.getInt("total_points"), row + 1), matchId);
    }

    @Scheduled(fixedDelayString = "${game.scoring.interval-ms:1000}")
    @Transactional
    public void scoreCompletedOvers() {
        List<PendingOver> overs = jdbc.query("SELECT DISTINCT match_id,cycle,innings,over_number FROM predictions WHERE scored=FALSE ORDER BY match_id,cycle,innings,over_number",
                (rs, row) -> new PendingOver(rs.getString("match_id"), rs.getInt("cycle"), rs.getInt("innings"), rs.getInt("over_number")));
        for (PendingOver over : overs) score(over);
    }

    private void score(PendingOver over) {
        Map<String, Object> state = jdbc.queryForMap("SELECT cycle,innings,legal_balls FROM match_state WHERE match_id=?", over.matchId());
        int currentCycle = ((Number) state.get("cycle")).intValue();
        int currentInnings = ((Number) state.get("innings")).intValue();
        Integer legal = jdbc.queryForObject("SELECT COUNT(*) FROM balls WHERE match_id=? AND cycle=? AND innings=? AND over_number=? AND legal=TRUE",
                Integer.class, over.matchId(), over.cycle(), over.innings(), over.over());
        boolean finished = over.cycle() < currentCycle || (over.cycle() == currentCycle && over.innings() < currentInnings)
                || (over.cycle() == currentCycle && over.innings() == currentInnings && legal != null && legal >= 6);
        if (!finished) return;
        Integer runs = jdbc.queryForObject("SELECT COALESCE(SUM(total_runs),0) FROM balls WHERE match_id=? AND cycle=? AND innings=? AND over_number=?",
                Integer.class, over.matchId(), over.cycle(), over.innings(), over.over());
        String actual = bucket(runs == null ? 0 : runs);
        List<ScoredPrediction> predictions = jdbc.query("SELECT id,user_id,user_name,bucket FROM predictions WHERE match_id=? AND cycle=? AND innings=? AND over_number=? AND scored=FALSE FOR UPDATE",
                (rs, row) -> new ScoredPrediction(UUID.fromString(rs.getString("id")), UUID.fromString(rs.getString("user_id")),
                        rs.getString("user_name"), rs.getString("bucket")), over.matchId(), over.cycle(), over.innings(), over.over());
        Timestamp scoredAt = Timestamp.from(Instant.now());
        for (ScoredPrediction prediction : predictions) {
            int points = prediction.bucket().equals(actual) ? 10 : adjacent(prediction.bucket(), actual) ? 3 : 0;
            int changed = jdbc.update("UPDATE predictions SET scored=TRUE,points=?,scored_at=? WHERE id=? AND scored=FALSE", points, scoredAt, prediction.id());
            if (changed == 1) {
                int updated = jdbc.update("UPDATE leaderboard_totals SET user_name=?,total_points=total_points+?,achieved_at=? WHERE user_id=? AND match_id=?",
                        prediction.userName(), points, scoredAt, prediction.userId(), over.matchId());
                if (updated == 0) jdbc.update("INSERT INTO leaderboard_totals(user_id,match_id,user_name,total_points,achieved_at) VALUES(?,?,?,?,?)",
                        prediction.userId(), over.matchId(), prediction.userName(), points, scoredAt);
            }
        }
    }

    private static String bucket(int runs) { return runs <= 5 ? "0-5" : runs <= 10 ? "6-10" : "11+"; }
    private static boolean adjacent(String predicted, String actual) {
        return ("0-5".equals(predicted) && "6-10".equals(actual)) || ("6-10".equals(predicted) && !"6-10".equals(actual));
    }
    private record PendingOver(String matchId, int cycle, int innings, int over) {}
    private record ScoredPrediction(UUID id, UUID userId, String userName, String bucket) {}
    public record PredictionReceipt(String id, String matchId, int cycle, int innings, int over, String bucket) {}
    public record LeaderboardEntry(String userId, String name, int points, int rank) {}
}
