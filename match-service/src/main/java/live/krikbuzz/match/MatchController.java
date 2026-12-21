package live.krikbuzz.match;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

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

    @PostMapping("/{id}/simulate")
    @PreAuthorize("hasRole('ADMIN')")
    public SimulationResponse simulate(@PathVariable String id, @Valid @RequestBody SimulationRequest request) {
        if (!"demo".equals(id)) throw new MatchService.MatchNotFoundException();
        return switch (request.action()) {
            case START -> { service.setPaused(false); yield new SimulationResponse("running", null); }
            case PAUSE -> { service.setPaused(true); yield new SimulationResponse("paused", null); }
            case NEXT_BALL -> new SimulationResponse("stepped", service.deliver(true));
        };
    }
    public record SimulationRequest(@NotNull SimulationAction action) {}
    public enum SimulationAction { START, PAUSE, NEXT_BALL }
    public record SimulationResponse(String status, Ball ball) {}
}
