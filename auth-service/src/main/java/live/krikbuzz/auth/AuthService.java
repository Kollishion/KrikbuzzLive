package live.krikbuzz.auth;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Instant;
import java.util.Date;
import java.util.Locale;
import live.krikbuzz.common.JwtKeys;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final com.nimbusds.jose.jwk.RSAKey signingKey;

    public AuthService(UserRepository users, PasswordEncoder encoder, com.nimbusds.jose.jwk.RSAKey signingKey) { this.users = users; this.encoder = encoder; this.signingKey = signingKey; }

    @Transactional
    public AuthResponse signup(String rawEmail, String password, String name) {
        String email = normalize(rawEmail);
        if (users.existsByEmail(email)) throw new AuthException(409, "duplicate_email", "An account with this email already exists");
        User user = users.save(new User(email, encoder.encode(password), name.strip(), "fan"));
        return response(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(String rawEmail, String password) {
        User user = users.findByEmail(normalize(rawEmail)).orElseThrow(AuthService::invalidCredentials);
        if (!encoder.matches(password, user.getPasswordHash())) throw invalidCredentials();
        return response(user);
    }

    private AuthResponse response(User user) { return new AuthResponse(token(user), new PublicUser(user.getId().toString(), user.getEmail(), user.getName(), user.getRole())); }
    private String token(User user) {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder().subject(user.getId().toString()).issuer("krikbuzz-auth").issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(3600))).claim("email", user.getEmail()).claim("roles", java.util.List.of(user.getRole())).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(signingKey.getKeyID()).build(), claims);
        try { jwt.sign(new RSASSASigner(signingKey.toPrivateKey())); return jwt.serialize(); } catch (JOSEException e) { throw new IllegalStateException("JWT signing failed", e); }
    }
    private static String normalize(String email) { return email.strip().toLowerCase(Locale.ROOT); }
    private static AuthException invalidCredentials() { return new AuthException(401, "invalid_credentials", "Email or password is incorrect"); }
    public record PublicUser(String id, String email, String name, String role) {}
    public record AuthResponse(String token, PublicUser user) {}
}
