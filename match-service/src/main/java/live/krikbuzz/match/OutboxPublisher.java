package live.krikbuzz.match;

import live.krikbuzz.common.MatchEvent;

public interface OutboxPublisher {
    void publish(String key, MatchEvent event);
}
