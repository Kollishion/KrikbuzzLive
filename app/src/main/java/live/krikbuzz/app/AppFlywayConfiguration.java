package live.krikbuzz.app;

import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppFlywayConfiguration {
    @Bean(initMethod = "migrate") Flyway authMigrations(DataSource dataSource) {
        return Flyway.configure().dataSource(dataSource).locations("classpath:db/auth-migration")
                .schemas("auth").defaultSchema("auth").createSchemas(true).load();
    }

    @Bean(initMethod = "migrate") Flyway matchMigrations(DataSource dataSource) {
        return Flyway.configure().dataSource(dataSource).locations("classpath:db/match-migration")
                .schemas("match_data").defaultSchema("match_data").createSchemas(true).load();
    }
}
