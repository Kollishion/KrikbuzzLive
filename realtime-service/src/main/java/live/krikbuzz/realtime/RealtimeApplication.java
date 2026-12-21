package live.krikbuzz.realtime;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.EnableKafka;

@SpringBootApplication
@EnableKafka
public class RealtimeApplication {
    public static void main(String[] args) { SpringApplication.run(RealtimeApplication.class, args); }
}
