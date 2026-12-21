package live.krikbuzz.match;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "simulator.enabled", havingValue = "true")
public class Simulator {
    private final MatchService matches;
    public Simulator(MatchService matches) { this.matches = matches; }
    @Scheduled(fixedDelayString = "${simulator.interval-ms:2000}")
    public void deliver() { matches.deliver(); }
}
