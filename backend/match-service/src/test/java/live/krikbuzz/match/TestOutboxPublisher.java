package live.krikbuzz.match;

import live.krikbuzz.common.MatchEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("test")
class TestOutboxPublisher implements OutboxPublisher {
    @Override public void publish(String key, MatchEvent event) {}
}
