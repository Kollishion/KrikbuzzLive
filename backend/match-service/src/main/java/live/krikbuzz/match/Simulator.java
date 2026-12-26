package live.krikbuzz.match;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

@Component
@ConditionalOnProperty(name = "simulator.enabled", havingValue = "true")
public class Simulator {
    private final MatchService matches;
    private final SimulatorAdvisoryLock lock;
    public Simulator(MatchService matches, SimulatorAdvisoryLock lock, @Value("${simulator.interval-ms:2000}") int intervalMs) {
        if (intervalMs < 1 || intervalMs > 30000) throw new IllegalArgumentException("simulator.interval-ms must be between 1 and 3000");
        this.matches = matches;
        this.lock = lock;
    }
    @Scheduled(fixedDelayString = "${simulator.interval-ms:2000}")
    public void deliver() { if (lock.acquired()) matches.deliver(); }
}
