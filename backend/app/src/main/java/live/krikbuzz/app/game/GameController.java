package live.krikbuzz.app.game;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches/{id}")
public class GameController {
    private final GameService game;
    public GameController(GameService game) { this.game = game; }

    @PostMapping("/predictions")
    public GameService.PredictionReceipt predict(@PathVariable String id, @Valid @RequestBody PredictionRequest request,
                                                   @AuthenticationPrincipal Jwt jwt) {
        return game.predict(id, UUID.fromString(jwt.getSubject()), request.innings(), request.over(), request.bucket());
    }

    @GetMapping("/leaderboard")
    public Leaderboard leaderboard(@PathVariable String id) {
        return new Leaderboard(game.leaderboard(id));
    }

    public record PredictionRequest(@Min(1) @Max(2) int innings, @Min(1) @Max(20) int over,
                                    @NotBlank @Pattern(regexp = "0-5|6-10|11\\+") String bucket) {}
    public record Leaderboard(java.util.List<GameService.LeaderboardEntry> entries) {}
}
