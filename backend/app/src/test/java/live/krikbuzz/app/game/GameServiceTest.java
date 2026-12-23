package live.krikbuzz.app.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import live.krikbuzz.auth.AuthService;
import live.krikbuzz.match.MatchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class GameServiceTest {
    @Autowired GameService game;
    @Autowired MatchService matches;
    @Autowired AuthService auth;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach void resetDemo() {
        jdbc.update("DELETE FROM leaderboard_totals");
        jdbc.update("DELETE FROM predictions");
        jdbc.update("DELETE FROM match_outbox");
        jdbc.update("DELETE FROM balls");
        jdbc.update("UPDATE match_state SET last_seq=0, cycle=1, innings=1, runs=0, wickets=0, legal_balls=0, target=NULL, completed=FALSE, simulator_paused=FALSE, striker='A. Sharma', non_striker='R. Khan' WHERE match_id='demo'");
    }

    @Test void predictionLocksAfterFirstDeliveryAndScoresCompletedOverOnce() {
        var user = auth.signup("game-" + UUID.randomUUID() + "@example.com", "safe-password-123", "Game Fan").user();
        UUID userId = UUID.fromString(user.id());
        game.predict("demo", userId, 1, 1, "6-10");
        assertThatThrownBy(() -> game.predict("demo", userId, 1, 1, "0-5"))
                .isInstanceOf(GameException.class).hasMessageContaining("already predicted");

        for (int index = 0; index < 6; index++) matches.deliver();
        game.scoreCompletedOvers();
        game.scoreCompletedOvers();

        assertThat(game.leaderboard("demo")).singleElement().satisfies(entry -> {
            assertThat(entry.userId()).isEqualTo(userId.toString());
            assertThat(entry.points()).isEqualTo(10);
            assertThat(entry.rank()).isEqualTo(1);
        });
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM predictions WHERE scored=TRUE AND points=10", Integer.class)).isEqualTo(1);
    }

    @Test void predictionIsClosedOnceTheOverHasStarted() {
        var user = auth.signup("lock-" + UUID.randomUUID() + "@example.com", "safe-password-123", "Lock Fan").user();
        matches.deliver();
        assertThatThrownBy(() -> game.predict("demo", UUID.fromString(user.id()), 1, 1, "6-10"))
                .isInstanceOf(GameException.class).hasMessageContaining("already started");
    }
}
