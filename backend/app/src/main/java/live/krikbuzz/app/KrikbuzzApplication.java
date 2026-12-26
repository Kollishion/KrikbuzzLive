package live.krikbuzz.app;

import live.krikbuzz.auth.AuthApplication;
import live.krikbuzz.auth.AuthConfiguration;
import live.krikbuzz.match.MatchApplication;
import live.krikbuzz.match.MatchSecurity;
import live.krikbuzz.realtime.RealtimeApplication;
import live.krikbuzz.realtime.RealtimeSecurity;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@SpringBootApplication
@ComponentScan(basePackages = "live.krikbuzz", excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
        classes = {AuthApplication.class, AuthConfiguration.class, MatchApplication.class, RealtimeApplication.class, MatchSecurity.class, RealtimeSecurity.class}))
@EntityScan("live.krikbuzz.auth")
@EnableJpaRepositories("live.krikbuzz.auth")
@EnableScheduling
@EnableMethodSecurity
public class KrikbuzzApplication {
    public static void main(String[] args) { SpringApplication.run(KrikbuzzApplication.class, args); }
}
