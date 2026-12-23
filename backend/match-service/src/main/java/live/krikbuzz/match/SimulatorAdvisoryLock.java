package live.krikbuzz.match;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.sql.DataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "simulator.enabled", havingValue = "true")
public class SimulatorAdvisoryLock {
    private static final long LOCK_KEY = 0x4b52494bL;
    private static final Set<Long> TEST_LOCKS = ConcurrentHashMap.newKeySet();
    private final DataSource dataSource;
    private Connection lockConnection;
    private boolean acquired;
    private boolean postgres;

    public SimulatorAdvisoryLock(DataSource dataSource) { this.dataSource = dataSource; }

    @PostConstruct
    public void acquire() {
        try {
            lockConnection = dataSource.getConnection();
            postgres = lockConnection.getMetaData().getDatabaseProductName().equalsIgnoreCase("PostgreSQL");
            if (postgres) {
                try (var statement = lockConnection.prepareStatement("SELECT pg_try_advisory_lock(?)")) {
                    statement.setLong(1, LOCK_KEY);
                    try (var result = statement.executeQuery()) { acquired = result.next() && result.getBoolean(1); }
                }
                if (!acquired) closeConnection();
            } else {
                acquired = TEST_LOCKS.add(LOCK_KEY);
                closeConnection();
            }
        } catch (SQLException e) {
            closeConnection();
            throw new IllegalStateException("Could not acquire simulator advisory lock", e);
        }
    }

    public boolean acquired() { return acquired; }

    @PreDestroy
    public void release() {
        if (postgres && acquired && lockConnection != null) {
            try (var statement = lockConnection.prepareStatement("SELECT pg_advisory_unlock(?)")) {
                statement.setLong(1, LOCK_KEY);
                statement.execute();
            } catch (SQLException ignored) {
                // Closing the dedicated PostgreSQL connection releases its session lock.
            }
        } else if (acquired) TEST_LOCKS.remove(LOCK_KEY);
        closeConnection();
        acquired = false;
    }

    private void closeConnection() {
        if (lockConnection != null) {
            try { lockConnection.close(); } catch (SQLException ignored) { /* Connection close releases the lock. */ }
            lockConnection = null;
        }
    }
}
