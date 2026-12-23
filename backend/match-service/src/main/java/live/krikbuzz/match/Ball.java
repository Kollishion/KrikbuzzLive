package live.krikbuzz.match;

import java.time.Instant;

public record Ball(String type, String matchId, int cycle, long seq, int innings, int over, int ball,
                   boolean legal, String striker, String nonStriker, String bowler, int runsOffBat,
                   Extras extras, int totalRuns, Wicket wicket, Score score, Instant createdAt) {
    public record Extras(String type, int runs) {}
    public record Wicket(String kind, String playerOut, String fielder) {}
    public record Score(int runs, int wickets, String overs, double runRate, Integer target) {}
}
