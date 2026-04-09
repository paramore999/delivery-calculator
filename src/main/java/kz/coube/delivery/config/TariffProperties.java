package kz.coube.delivery.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/**
 * Тарифные параметры, вынесенные в конфигурацию.
 * <p>
 * Текущая архитектура (YAML) намеренно изолирует бизнес-логику от конкретного
 * источника тарифов. При переходе на БД достаточно заменить этот бин на
 * репозиторий — сервис расчёта останется неизменным.
 */
@Component
@ConfigurationProperties(prefix = "delivery")
@Validated
@Getter
@Setter
public class TariffProperties {

    private Tariff tariff = new Tariff();
    private Validation validation = new Validation();

    @NotBlank
    private String currency = "KZT";

    @Getter
    @Setter
    public static class Tariff {

        @Positive
        private double baseRatePerKmTon = 8.0;

        @DecimalMin("0.0")
        private double urgentSurchargeRate = 0.20;

        @DecimalMin("0.0")
        private double fragileSurchargeRate = 0.10;

        @DecimalMin("0.0")
        private double oversizedSurchargeRate = 0.25;
    }

    @Getter
    @Setter
    public static class Validation {

        private int minDistanceKm = 1;
        private int maxDistanceKm = 5000;
        private double minWeightTon = 0.1;
        private double maxWeightTon = 120.0;
    }
}
