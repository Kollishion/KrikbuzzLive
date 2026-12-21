package live.krikbuzz.match;

import static org.assertj.core.api.Assertions.assertThat;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class SimulatorAdvisoryLockTest {
    @Autowired DataSource dataSource;

    @Test void onlyOneSimulatorInstanceCanAcquireTheMatchLock() {
        var first = new SimulatorAdvisoryLock(dataSource);
        var second = new SimulatorAdvisoryLock(dataSource);
        first.acquire();
        second.acquire();
        try {
            assertThat(first.acquired()).isTrue();
            assertThat(second.acquired()).isFalse();
        } finally {
            second.release();
            first.release();
        }
    }
}
