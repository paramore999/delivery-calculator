package kz.coube.delivery.exception;

import kz.coube.delivery.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

/**
 * Централизованная обработка ошибок.
 *
 * <p>Всё, что связано с форматированием ответов об ошибках, сосредоточено
 * здесь — контроллеры и сервисы ничего не знают об HTTP-статусах.</p>
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Ошибки Bean Validation — поля не прошли @Valid.
     * Собираем все нарушения и возвращаем списком, чтобы клиент
     * мог отобразить ошибки сразу по всем полям формы.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<String> messages = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .toList();

        log.warn("Validation failed: {}", messages);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.of(400, "Validation Failed", messages));
    }

    /**
     * Невалидный JSON или некорректное значение enum (например, cargoType: "UNKNOWN").
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
        String message = extractEnumMessage(ex.getMessage());
        log.warn("Message not readable: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.of(400, "Bad Request", message));
    }

    /**
     * Страховка от непредвиденных ошибок — не даём стек-трейсу уйти клиенту.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(500, "Internal Server Error", "Внутренняя ошибка сервера"));
    }

    private String extractEnumMessage(String raw) {
        if (raw != null && raw.contains("CargoType")) {
            return "cargoType: недопустимое значение. Разрешены: STANDARD, FRAGILE, OVERSIZED";
        }
        return "Некорректное тело запроса";
    }
}
