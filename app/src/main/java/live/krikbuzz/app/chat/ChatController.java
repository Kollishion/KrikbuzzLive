package live.krikbuzz.app.chat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches/{id}/chat")
public class ChatController {
    private final ChatService chat;
    public ChatController(ChatService chat) { this.chat = chat; }
    @PostMapping public ChatMessage send(@PathVariable String id, @Valid @RequestBody ChatRequest request,
                                         @AuthenticationPrincipal Jwt jwt) {
        return chat.send(id, UUID.fromString(jwt.getSubject()), request.text());
    }
    public record ChatRequest(@NotBlank @Size(min = 1, max = 300) String text) {}
}
