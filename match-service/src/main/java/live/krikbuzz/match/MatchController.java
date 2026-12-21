package live.krikbuzz.match;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches")
public class MatchController {
    private final MatchService service;
    public MatchController(MatchService service) { this.service = service; }
    @GetMapping public List<?> matches() { return service.matches(); }
    @GetMapping("/{id}/balls") public BallsResponse balls(@PathVariable String id, @RequestParam(defaultValue = "0") long since) {
        if (since < 0) throw new IllegalArgumentException("since must be zero or greater");
        return new BallsResponse(service.balls(id, since));
    }
    public record BallsResponse(List<Ball> balls) {}
}
