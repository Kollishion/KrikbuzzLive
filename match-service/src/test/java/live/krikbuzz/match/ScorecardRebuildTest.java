package live.krikbuzz.match;

import static org.assertj.core.api.Assertions.assertThat;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScorecardRebuildTest {
    @Test void rebuildsRunsWicketsAndLegalOversIncludingExtras() {
        var balls = List.of(ball(1, true, 4, "none", 0, null), ball(2, false, 0, "wide", 1, null),
                ball(3, true, 0, "bye", 2, null), ball(4, true, 1, "none", 0, new Ball.Wicket("run_out", "A", "B")));
        assertThat(Scorecard.rebuild(balls)).isEqualTo(new Scorecard.State(8, 1, 3));
        assertThat(Scorecard.rebuild(balls).overs()).isEqualTo("0.3");
        assertThat(Scorecard.rebuild(balls).runRate()).isEqualTo(16d);
    }
    @Test void rateIsZeroBeforeFirstLegalDelivery() {
        assertThat(Scorecard.rebuild(List.of()).runRate()).isZero();
    }
    @Test void rebuildKeepsInningsAndCyclesSeparate() {
        List<Ball> history = List.of(
                ballAt(1, 1, 1, 1, true, 4, null),
                ballAt(2, 1, 2, 1, true, 1, new Ball.Wicket("bowled", "A", null)),
                ballAt(3, 2, 1, 1, true, 2, null));
        assertThat(Scorecard.rebuildInnings(history)).containsExactly(
                new Scorecard.InningsState(1, 1, 4, 0, 1),
                new Scorecard.InningsState(1, 2, 1, 1, 1),
                new Scorecard.InningsState(2, 1, 2, 0, 1));
    }
    private Ball ball(long seq, boolean legal, int bat, String extraType, int extraRuns, Ball.Wicket wicket) {
        return new Ball("ball", "demo", 1, seq, 1, 1, (int) seq, legal, "A", "B", "C", bat,
                new Ball.Extras(extraType, extraRuns), bat + extraRuns, wicket,
                new Ball.Score(0, 0, "0.0", 0, null), Instant.EPOCH);
    }
    private Ball ballAt(long seq, int cycle, int innings, int runs, boolean legal, int total, Ball.Wicket wicket) {
        return new Ball("ball", "demo", cycle, seq, innings, 1, 1, legal, "A", "B", "C", runs,
                new Ball.Extras("none", 0), total, wicket, new Ball.Score(total, wicket == null ? 0 : 1, "0.1", total * 6d, null), Instant.EPOCH);
    }
}
