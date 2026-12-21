package live.krikbuzz.realtime;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DltReplayControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean DltReplayService replay;

    @Test @WithMockUser(roles = "FAN") void replayCommandIsAdminOnly() throws Exception {
        mvc.perform(post("/internal/admin/dlt/replay").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"topic\":\"match.events.v1.DLT\",\"partition\":1,\"offset\":42}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error.code").value("forbidden"));
    }

    @Test @WithMockUser(roles = "ADMIN") void adminCanRequestReplayOfADeadLetterOffset() throws Exception {
        when(replay.replay("match.events.v1.DLT", 1, 42)).thenReturn(new DltReplayService.ReplayResult("match.events.v1", 1, 42, "demo"));
        mvc.perform(post("/internal/admin/dlt/replay").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"topic\":\"match.events.v1.DLT\",\"partition\":1,\"offset\":42}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.topic").value("match.events.v1"));
        verify(replay).replay(eq("match.events.v1.DLT"), eq(1), eq(42L));
    }
}
