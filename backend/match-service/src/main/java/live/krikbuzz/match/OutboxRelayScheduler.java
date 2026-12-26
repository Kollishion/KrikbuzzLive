package live.krikbuzz.match;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "outbox.relay.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRelayScheduler {
    private final OutboxRelay relay;
    public OutboxRelayScheduler(OutboxRelay relay) { this.relay = relay; }
    @Scheduled(fixedDelay = 100)
    public void relayOne() { relay.publishNext(); }
}
