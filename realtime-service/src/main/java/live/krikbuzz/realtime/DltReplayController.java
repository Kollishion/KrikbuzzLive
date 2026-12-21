package live.krikbuzz.realtime;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/internal/admin/dlt")
public class DltReplayController {
    private final DltReplayService replay;
    public DltReplayController(DltReplayService replay) { this.replay = replay; }
    @PostMapping("/replay")
    @PreAuthorize("hasRole('ADMIN')")
    public DltReplayService.ReplayResult replay(@Valid @RequestBody ReplayRequest request) {
        return replay.replay(request.topic(), request.partition(), request.offset());
    }
    public record ReplayRequest(@NotBlank String topic, @Min(0) int partition, @Min(0) long offset) {}
}
