package live.krikbuzz.match;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class MatchErrors {
    @ExceptionHandler(MatchService.MatchNotFoundException.class)
    ResponseEntity<?> notFound() { return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", Map.of("code", "match_not_found", "message", "Match not found"))); }
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<?> badRequest(IllegalArgumentException e) { return ResponseEntity.badRequest().body(Map.of("error", Map.of("code", "validation_error", "message", e.getMessage()))); }
}
