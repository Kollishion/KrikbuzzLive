package live.krikbuzz.app;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LogoutController {

    private final JwtRevocationService revocations;

    public LogoutController(JwtRevocationService revocations) {
        this.revocations = revocations;
    }

    @PostMapping("/api/auth/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal Jwt jwt) {
        revocations.revoke(jwt);
        return ResponseEntity.noContent().build();
    }
}
