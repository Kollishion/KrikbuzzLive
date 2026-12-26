package live.krikbuzz.app;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import live.krikbuzz.match.MatchService;
import live.krikbuzz.realtime.MatchHistory;
import org.springframework.stereotype.Component;

@Component
public class DatabaseMatchHistory implements MatchHistory {
    private final MatchService matches;
    private final ObjectMapper mapper;

    public DatabaseMatchHistory(MatchService matches, ObjectMapper mapper) {
        this.matches = matches;
        this.mapper = mapper;
    }

    @Override public List<String> balls(String matchId, long since) {
        return matches.balls(matchId, since).stream().map(ball -> {
            try { return mapper.writeValueAsString(ball); }
            catch (Exception exception) { throw new IllegalStateException("Could not serialize ball history", exception); }
        }).toList();
    }
}
