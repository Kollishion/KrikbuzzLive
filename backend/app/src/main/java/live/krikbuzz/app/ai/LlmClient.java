package live.krikbuzz.app.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LlmClient {
    private final ObjectMapper mapper;
    private final String apiKey;
    private final String endpoint;
    private final String model;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(1500)).build();

    public LlmClient(ObjectMapper mapper, @Value("${LLM_API_KEY:}") String apiKey,
                     @Value("${LLM_API_URL:https://openrouter.ai/api/v1/chat/completions}") String endpoint,
                     @Value("${LLM_MODEL:openai/gpt-4o-mini}") String model) {
        this.mapper = mapper; this.apiKey = apiKey; this.endpoint = endpoint; this.model = model;
    }

    public Optional<String> complete(String systemPrompt, String userPrompt) {
        if (apiKey.isBlank()) return Optional.empty();
        try {
            String body = mapper.writeValueAsString(Map.of("model", model, "temperature", 0,
                    "messages", List.of(Map.of("role", "system", "content", systemPrompt), Map.of("role", "user", "content", userPrompt))));
            HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint)).timeout(Duration.ofMillis(1500))
                    .header("Authorization", "Bearer " + apiKey).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) return Optional.empty();
            String content = mapper.readTree(response.body()).path("choices").path(0).path("message").path("content").asText();
            return content.isBlank() ? Optional.empty() : Optional.of(content.strip());
        } catch (Exception exception) {
            System.getLogger(LlmClient.class.getName()).log(System.Logger.Level.WARNING, "LLM request failed", exception);
            return Optional.empty();
        }
    }
}
