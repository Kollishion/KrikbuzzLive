package live.krikbuzz.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuthController {
    private final AuthService auth;
    public AuthController(AuthService auth) { this.auth = auth; }
    @PostMapping("/api/auth/signup") public AuthService.AuthResponse signup(@Valid @RequestBody SignupRequest request) { return auth.signup(request.email(), request.password(), request.name()); }
    @PostMapping("/api/auth/login") public AuthService.AuthResponse login(@Valid @RequestBody LoginRequest request) { return auth.login(request.email(), request.password()); }

    @ExceptionHandler(AuthException.class) ResponseEntity<live.krikbuzz.common.ApiError> authError(AuthException e) { return ResponseEntity.status(e.getStatus()).body(new live.krikbuzz.common.ApiError(new live.krikbuzz.common.ApiError.Detail(e.getCode(), e.getMessage()))); }
    @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class) ResponseEntity<live.krikbuzz.common.ApiError> validation() { return ResponseEntity.badRequest().body(new live.krikbuzz.common.ApiError(new live.krikbuzz.common.ApiError.Detail("validation_error", "Request fields are invalid"))); }
    public record SignupRequest(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(min = 8, max = 72) String password, @NotBlank @Size(max = 100) String name) {}
    public record LoginRequest(@NotBlank @Email @Size(max = 254) String email, @NotBlank String password) {}
}
