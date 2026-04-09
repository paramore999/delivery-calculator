package kz.coube.delivery.dto;

import lombok.Builder;

/**
 * Результат расчёта стоимости доставки.
 *
 * <p>Все компоненты цены возвращаются отдельно — это позволяет клиенту
 * отображать детализацию счёта без повторного вычисления на стороне фронта.</p>
 */
@Builder
public record DeliveryResponse(
        long basePrice,
        long urgentSurcharge,
        long cargoTypeSurcharge,
        long totalPrice,
        String currency
) {}
