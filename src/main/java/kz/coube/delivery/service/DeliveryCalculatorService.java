package kz.coube.delivery.service;

import kz.coube.delivery.config.TariffProperties;
import kz.coube.delivery.dto.DeliveryRequest;
import kz.coube.delivery.dto.DeliveryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Сервис расчёта стоимости доставки.
 *
 * <h3>Формула</h3>
 * <pre>
 *   basePrice          = distanceKm × weightTon × baseRatePerKmTon
 *   urgentSurcharge    = isUrgent  ? basePrice × 0.20 : 0
 *   cargoTypeSurcharge = basePrice × ставка(cargoType)
 *   totalPrice         = basePrice + urgentSurcharge + cargoTypeSurcharge
 * </pre>
 *
 * <h3>Изоляция</h3>
 * <p>Сервис принимает {@link TariffProperties} через конструктор, а не обращается
 * к БД или YAML напрямую. Это ключевое архитектурное решение: при переходе
 * на хранение тарифов в БД нужно лишь научить {@code TariffProperties} читать
 * данные из репозитория — сам сервис не изменится ни на одну строку.</p>
 */
@Service
@RequiredArgsConstructor
public class DeliveryCalculatorService {

    private final TariffProperties tariffProperties;

    public DeliveryResponse calculate(DeliveryRequest request) {
        TariffProperties.Tariff tariff = tariffProperties.getTariff();

        long basePrice = Math.round(
                request.distanceKm() * request.weightTon() * tariff.getBaseRatePerKmTon()
        );

        long urgentSurcharge = Boolean.TRUE.equals(request.isUrgent())
                ? Math.round(basePrice * tariff.getUrgentSurchargeRate())
                : 0L;

        long cargoTypeSurcharge = Math.round(
                basePrice * resolveCargoSurchargeRate(request, tariff)
        );

        long totalPrice = basePrice + urgentSurcharge + cargoTypeSurcharge;

        return DeliveryResponse.builder()
                .basePrice(basePrice)
                .urgentSurcharge(urgentSurcharge)
                .cargoTypeSurcharge(cargoTypeSurcharge)
                .totalPrice(totalPrice)
                .currency(tariffProperties.getCurrency())
                .build();
    }

    /**
     * Возвращает ставку надбавки для типа груза.
     *
     * <p>Switch-expression с exhaustive matching: если добавится новый {@code CargoType},
     * компилятор принудит обработать его здесь — не даст молча проигнорировать.</p>
     */
    private double resolveCargoSurchargeRate(DeliveryRequest request, TariffProperties.Tariff tariff) {
        return switch (request.cargoType()) {
            case STANDARD -> 0.0;
            case FRAGILE -> tariff.getFragileSurchargeRate();
            case OVERSIZED -> tariff.getOversizedSurchargeRate();
        };
    }
}
