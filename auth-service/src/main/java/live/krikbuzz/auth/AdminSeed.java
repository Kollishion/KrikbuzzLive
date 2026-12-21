package live.krikbuzz.auth;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminSeed implements ApplicationRunner {
    private final Environment environment;
    private final UserRepository users;
    private final org.springframework.security.crypto.password.PasswordEncoder encoder;

    public AdminSeed(Environment environment, UserRepository users, org.springframework.security.crypto.password.PasswordEncoder encoder) { this.environment = environment; this.users = users; this.encoder = encoder; }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        String email = environment.getProperty("ADMIN_EMAIL");
        String password = environment.getProperty("ADMIN_PASSWORD");
        if (email == null || email.isBlank() || password == null || password.isBlank()) return;
        String normalized = email.strip().toLowerCase(java.util.Locale.ROOT);
        if (users.existsByEmail(normalized)) return;
        String name = environment.getProperty("ADMIN_NAME", "Krikbuzz Admin").strip();
        users.save(new User(normalized, encoder.encode(password), name, "admin"));
    }
}
