package live.krikbuzz.match;

import java.util.List;

public final class Scorecard {
    private Scorecard() {}
    public record State(int runs, int wickets, int legalBalls) {
        public String overs() { return (legalBalls / 6) + "." + (legalBalls % 6); }
        public double runRate() { return legalBalls == 0 ? 0d : runs * 6d / legalBalls; }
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
