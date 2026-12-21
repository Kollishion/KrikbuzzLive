package live.krikbuzz.app.game;

import live.krikbuzz.common.ApiError;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = GameController.class)
public class GameErrorHandler {
    @ExceptionHandler(GameException.class)
    ResponseEntity<ApiError> handle(GameException exception) {
        return ResponseEntity.status(exception.status()).body(new ApiError(new ApiError.Detail(exception.code(), exception.getMessage())));
    }
}
