package kz.coube.delivery.dto;

import jakarta.validation.constraints.*;
import kz.coube.delivery.model.CargoType;
import lombok.Builder;

/**
 * Входные параметры расчёта стоимости доставки.
 *
 * <p>Валидация диапазонов умышленно сделана через аннотации Bean Validation,
 * а не через код сервиса — это разделяет ответственности и позволяет
 * фреймворку автоматически формировать 400-ответы.</p>
 */
@Builder
public record DeliveryRequest(

        @NotNull(message = "distanceKm обязателен")
        @DecimalMin(value = "1", message = "distanceKm должен быть не менее 1")
        @DecimalMax(value = "5000", message = "distanceKm должен быть не более 5000")
        Double distanceKm,

        @NotNull(message = "weightTon обязателен")
        @DecimalMin(value = "0.1", message = "weightTon должен быть не менее 0.1")
        @DecimalMax(value = "120", message = "weightTon должен быть не более 120")
        Double weightTon,

        @NotNull(message = "cargoType обязателен (STANDARD, FRAGILE, OVERSIZED)")
        CargoType cargoType,

        @NotNull(message = "isUrgent обязателен")
        Boolean isUrgent
) {}
