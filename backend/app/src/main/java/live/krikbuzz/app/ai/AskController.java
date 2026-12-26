package live.krikbuzz.app.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches/{id}/ask")
public class AskController {
    private final AskService ask;
    public AskController(AskService ask) { this.ask = ask; }
    @PostMapping public Answer answer(@PathVariable String id, @Valid @RequestBody AskRequest request) {
        return new Answer(ask.answer(id, request.question()));
    }
    public record AskRequest(@NotBlank @Size(min = 1, max = 500) String question) {}
    public record Answer(String answer) {}
}
