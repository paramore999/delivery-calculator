package kz.coube.delivery.dto;

import java.time.Instant;
import java.util.List;

/**
 * Унифицированный формат ответа при ошибках.
 * Клиент всегда получает один и тот же JSON-контракт вне зависимости от вида ошибки.
 */
public record ErrorResponse(
        int status,
        String error,
        List<String> messages,
        Instant timestamp
) {
    public static ErrorResponse of(int status, String error, List<String> messages) {
        return new ErrorResponse(status, error, messages, Instant.now());
    }

    public static ErrorResponse of(int status, String error, String message) {
        return of(status, error, List.of(message));
    }
}
