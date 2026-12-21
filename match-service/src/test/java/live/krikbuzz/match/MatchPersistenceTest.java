package live.krikbuzz.match;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class MatchPersistenceTest {
    @Autowired MatchService matches;
    @Autowired JdbcTemplate jdbc;

    @Test void storedScorecardMatchesPureReplay() {
        Ball first = matches.deliver();
        Ball second = matches.deliver();
        List<Ball> history = matches.balls("demo", 0);
        Scorecard.State rebuilt = Scorecard.rebuild(history);
        var persisted = jdbc.queryForMap("SELECT runs, wickets, legal_balls FROM match_state WHERE match_id='demo'");
        assertThat(first.seq()).isEqualTo(1);
        assertThat(second.seq()).isEqualTo(2);
        assertThat(rebuilt.runs()).isEqualTo(((Number) persisted.get("runs")).intValue());
        assertThat(rebuilt.wickets()).isEqualTo(((Number) persisted.get("wickets")).intValue());
        assertThat(rebuilt.legalBalls()).isEqualTo(((Number) persisted.get("legal_balls")).intValue());
    }
}
