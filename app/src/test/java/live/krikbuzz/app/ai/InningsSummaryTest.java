package live.krikbuzz.app.ai;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class InningsSummaryTest {
    @Test void computesExactlyThreeHighlightsFromStoredInningsFacts() {
        assertThat(InningsSummaryService.buildHighlights(124, 7, "A. Sharma scored 42 runs", 9, 3))
                .hasSize(3)
                .contains("The innings ended on 124 runs for 7 wickets.", "A. Sharma scored 42 runs.", "The innings included 9 fours and 3 sixes.");
    }
}
