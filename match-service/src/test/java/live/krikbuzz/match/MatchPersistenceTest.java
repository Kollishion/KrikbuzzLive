package live.krikbuzz.match;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import org.springframework.security.test.context.support.WithMockUser;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class MatchPersistenceTest {
    @Autowired MatchService matches;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;

    @BeforeEach void resetDemo() {
        jdbc.update("DELETE FROM balls");
        jdbc.update("UPDATE match_state SET last_seq=0, cycle=1, innings=1, runs=0, wickets=0, legal_balls=0, target=NULL, completed=FALSE, simulator_paused=FALSE, striker='A. Sharma', non_striker='R. Khan' WHERE match_id='demo'");
    }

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

    @Test void aWicketIsStoredAndCountedInTheScorecard() {
        jdbc.update("UPDATE match_state SET last_seq=10 WHERE match_id='demo'");
        Ball wicket = matches.deliver();
        assertThat(wicket.wicket()).isNotNull();
        assertThat(wicket.wicket().kind()).isEqualTo("bowled");
        assertThat(Scorecard.rebuild(matches.balls("demo", 0)).wickets()).isEqualTo(1);
    }

    @Test void firstInningsEndSetsTargetAndStartsSecondInnings() {
        jdbc.update("UPDATE match_state SET runs=100, legal_balls=119 WHERE match_id='demo'");
        Ball lastBall = matches.deliver();
        var state = jdbc.queryForMap("SELECT cycle, innings, runs, wickets, legal_balls, target FROM match_state WHERE match_id='demo'");
        assertThat(lastBall.innings()).isEqualTo(1);
        assertThat(state.get("cycle")).isEqualTo(1);
        assertThat(state.get("innings")).isEqualTo(2);
        assertThat(state.get("runs")).isEqualTo(0);
        assertThat(state.get("legal_balls")).isEqualTo(0);
        assertThat(state.get("target")).isEqualTo(lastBall.totalRuns() + 101);
    }

    @Test void successfulChaseStartsNextCycleWithoutResettingSequence() {
        jdbc.update("UPDATE match_state SET innings=2, target=1, last_seq=1 WHERE match_id='demo'");
        Ball winningBall = matches.deliver();
        Ball nextCycleBall = matches.deliver();
        assertThat(winningBall.seq()).isEqualTo(2);
        assertThat(winningBall.innings()).isEqualTo(2);
        assertThat(nextCycleBall.seq()).isEqualTo(3);
        assertThat(nextCycleBall.cycle()).isEqualTo(2);
        assertThat(nextCycleBall.innings()).isEqualTo(1);
    }

    @Test @WithMockUser(roles = "FAN") void fanCannotControlSimulator() throws Exception {
        mvc.perform(post("/api/matches/demo/simulate").contentType("application/json").content("{\"action\":\"PAUSE\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error.code").value("forbidden"));
    }

    @Test void anonymousCannotControlSimulator() throws Exception {
        mvc.perform(post("/api/matches/demo/simulate").contentType("application/json").content("{\"action\":\"PAUSE\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error.code").value("unauthorized"));
    }

    @Test @WithMockUser(roles = "ADMIN") void adminCanPauseAndStepSimulator() throws Exception {
        mvc.perform(post("/api/matches/demo/simulate").contentType("application/json").content("{\"action\":\"PAUSE\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/matches/demo/simulate").contentType("application/json").content("{\"action\":\"NEXT_BALL\"}"))
                .andExpect(status().isOk());
        assertThat(matches.balls("demo", 0)).hasSize(1);
    }
}
