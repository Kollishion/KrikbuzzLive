package live.krikbuzz.app.chat;

import live.krikbuzz.common.ApiError;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = ChatController.class)
public class ChatErrorHandler {
    @ExceptionHandler(ChatException.class)
    ResponseEntity<ApiError> handle(ChatException exception) {
        return ResponseEntity.status(exception.status()).body(new ApiError(new ApiError.Detail(exception.code(), exception.getMessage())));
    }
}
