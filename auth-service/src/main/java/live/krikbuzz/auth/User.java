package live.krikbuzz.auth;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "users", schema = "auth", uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email"))
public class User {
    @Id private UUID id;
    @Column(nullable = false, length = 254) private String email;
    @Column(name = "password_hash", nullable = false) private String passwordHash;
    @Column(nullable = false, length = 100) private String name;
    @Column(nullable = false, length = 20) private String role;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    protected User() {}
    public User(String email, String passwordHash, String name, String role) { this.id = UUID.randomUUID(); this.email = email; this.passwordHash = passwordHash; this.name = name; this.role = role; this.createdAt = Instant.now(); }
    public UUID getId() { return id; } public String getEmail() { return email; } public String getPasswordHash() { return passwordHash; } public String getName() { return name; } public String getRole() { return role; }
}
