package live.krikbuzz.realtime;

import java.util.List;

@FunctionalInterface
public interface MatchHistory {
    List<String> balls(String matchId, long since);
}
