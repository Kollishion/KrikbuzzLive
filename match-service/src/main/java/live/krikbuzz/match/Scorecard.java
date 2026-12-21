package live.krikbuzz.match;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Scorecard {
    private Scorecard() {}
    public record State(int runs, int wickets, int legalBalls) {
        public String overs() { return (legalBalls / 6) + "." + (legalBalls % 6); }
        public double runRate() { return legalBalls == 0 ? 0d : runs * 6d / legalBalls; }
    }
    public record InningsState(int cycle, int innings, int runs, int wickets, int legalBalls) {}
    public static List<InningsState> rebuildInnings(List<Ball> balls) {
        Map<String, int[]> totals = new LinkedHashMap<>();
        Map<String, int[]> identity = new LinkedHashMap<>();
        for (Ball ball : balls) {
            String key = ball.cycle() + ":" + ball.innings();
            int[] score = totals.computeIfAbsent(key, ignored -> new int[3]);
            score[0] += ball.totalRuns();
            score[1] += ball.wicket() == null ? 0 : 1;
            score[2] += ball.legal() ? 1 : 0;
            identity.putIfAbsent(key, new int[] {ball.cycle(), ball.innings()});
        }
        return totals.entrySet().stream().map(entry -> {
            int[] id = identity.get(entry.getKey()), score = entry.getValue();
            return new InningsState(id[0], id[1], score[0], score[1], score[2]);
        }).toList();
    }
    public static State rebuild(List<Ball> balls) {
        int runs = 0, wickets = 0, legal = 0;
        for (Ball ball : balls) {
            runs += ball.totalRuns();
            if (ball.legal()) legal++;
            if (ball.wicket() != null) wickets++;
        }
        return new State(runs, wickets, legal);
    }
}
