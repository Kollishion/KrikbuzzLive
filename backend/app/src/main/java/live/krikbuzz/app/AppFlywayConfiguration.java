package live.krikbuzz.app;

import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;

@Configuration
public class AppFlywayConfiguration {
    @Bean(initMethod = "migrate") Flyway authMigrations(DataSource dataSource) {
        return Flyway.configure().dataSource(dataSource).locations("classpath:db/auth-migration")
                .schemas("auth").defaultSchema("auth").createSchemas(true).load();
    }

    @Bean(initMethod = "migrate") Flyway matchMigrations(DataSource dataSource,
                                                          @Value("${app.database.match-schema:match_data}") String schema) {
        return Flyway.configure().dataSource(dataSource).locations("classpath:db/match-migration")
                .schemas(schema).defaultSchema(schema).createSchemas(true).load();
    }
}
