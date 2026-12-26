package live.krikbuzz.app.ai;

import live.krikbuzz.common.ApiError;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = AskController.class)
public class AskErrorHandler {
    @ExceptionHandler(AskException.class)
    ResponseEntity<ApiError> handle(AskException exception) {
        return ResponseEntity.status(exception.status()).body(new ApiError(new ApiError.Detail(exception.code(), exception.getMessage())));
    }
}
