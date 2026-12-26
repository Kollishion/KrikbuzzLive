package live.krikbuzz.app.chat;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class ChatModeratorTest {
    private final ChatModerator moderator = new ChatModerator(new ObjectMapper(), "", "https://invalid.example", "unused", 1500L);
    @Test void normalizesCommonLetterSubstitutionsBeforeCheckingTheBlocklist() {
        assertThat(moderator.isAbusive("You are f.u.c.k!" )).isTrue();
        assertThat(moderator.isAbusive("This over was awful, I hate that shot")).isFalse();
    }
}
