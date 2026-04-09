package kz.coube.delivery.service;

import kz.coube.delivery.config.TariffProperties;
import kz.coube.delivery.dto.DeliveryRequest;
import kz.coube.delivery.dto.DeliveryResponse;
import kz.coube.delivery.model.CargoType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Чистые юнит-тесты без Spring-контекста.
 *
 * <p>Тесты работают на скорости компиляции — ни один ApplicationContext
 * здесь не поднимается. {@link TariffProperties} создаётся вручную,
 * что позволяет явно задавать тарифы для каждого сценария.</p>
 */
class DeliveryCalculatorServiceTest {

    private DeliveryCalculatorService service;

    @BeforeEach
    void setUp() {
        // Собираем TariffProperties вручную — никакого Spring
        TariffProperties props = new TariffProperties();
        props.getTariff().setBaseRatePerKmTon(8.0);
        props.getTariff().setUrgentSurchargeRate(0.20);
        props.getTariff().setFragileSurchargeRate(0.10);
        props.getTariff().setOversizedSurchargeRate(0.25);
        props.setCurrency("KZT");
        service = new DeliveryCalculatorService(props);
    }

    @Nested
    @DisplayName("Расчёт из ТЗ: 450 km, 12.5 t, FRAGILE, urgent")
    class ReferenceExample {

        @Test
        @DisplayName("basePrice = 450 * 12.5 * 8 = 45 000")
        void basePrice() {
            DeliveryResponse resp = calculate(450, 12.5, CargoType.FRAGILE, true);
            assertThat(resp.basePrice()).isEqualTo(45_000L);
        }

        @Test
        @DisplayName("urgentSurcharge = 45000 * 0.20 = 9 000")
        void urgentSurcharge() {
            DeliveryResponse resp = calculate(450, 12.5, CargoType.FRAGILE, true);
            assertThat(resp.urgentSurcharge()).isEqualTo(9_000L);
        }

        @Test
        @DisplayName("cargoTypeSurcharge = 45000 * 0.10 = 4 500")
        void cargoTypeSurcharge() {
            DeliveryResponse resp = calculate(450, 12.5, CargoType.FRAGILE, true);
            assertThat(resp.cargoTypeSurcharge()).isEqualTo(4_500L);
        }

        @Test
        @DisplayName("totalPrice = 45000 + 9000 + 4500 = 58 500")
        void totalPrice() {
            DeliveryResponse resp = calculate(450, 12.5, CargoType.FRAGILE, true);
            assertThat(resp.totalPrice()).isEqualTo(58_500L);
        }

        @Test
        @DisplayName("currency = KZT")
        void currency() {
            DeliveryResponse resp = calculate(450, 12.5, CargoType.FRAGILE, true);
            assertThat(resp.currency()).isEqualTo("KZT");
        }
    }

    @Nested
    @DisplayName("Надбавки за тип груза")
    class CargoTypeSurcharges {

        @Test
        @DisplayName("STANDARD: надбавка 0")
        void standard() {
            DeliveryResponse resp = calculate(100, 10, CargoType.STANDARD, false);
            assertThat(resp.cargoTypeSurcharge()).isZero();
        }

        @Test
        @DisplayName("FRAGILE: надбавка 10% от базовой")
        void fragile() {
            // base = 100 * 10 * 8 = 8000; surcharge = 800
            DeliveryResponse resp = calculate(100, 10, CargoType.FRAGILE, false);
            assertThat(resp.cargoTypeSurcharge()).isEqualTo(800L);
        }

        @Test
        @DisplayName("OVERSIZED: надбавка 25% от базовой")
        void oversized() {
            // base = 100 * 10 * 8 = 8000; surcharge = 2000
            DeliveryResponse resp = calculate(100, 10, CargoType.OVERSIZED, false);
            assertThat(resp.cargoTypeSurcharge()).isEqualTo(2_000L);
        }
    }

    @Nested
    @DisplayName("Надбавка за срочность")
    class UrgentSurcharge {

        @Test
        @DisplayName("Не срочно — нет надбавки")
        void notUrgent() {
            DeliveryResponse resp = calculate(100, 10, CargoType.STANDARD, false);
            assertThat(resp.urgentSurcharge()).isZero();
        }

        @Test
        @DisplayName("Срочно — 20% от базовой")
        void urgent() {
            // base = 100 * 10 * 8 = 8000; surcharge = 1600
            DeliveryResponse resp = calculate(100, 10, CargoType.STANDARD, true);
            assertThat(resp.urgentSurcharge()).isEqualTo(1_600L);
        }

        @Test
        @DisplayName("Надбавки за срочность и тип суммируются независимо от базы")
        void urgentAndFragile() {
            // base = 100 * 10 * 8 = 8000
            // urgent = 1600, fragile = 800, total = 10400
            DeliveryResponse resp = calculate(100, 10, CargoType.FRAGILE, true);
            assertThat(resp.totalPrice()).isEqualTo(10_400L);
        }
    }

    @Nested
    @DisplayName("Граничные значения")
    class BoundaryValues {

        @Test
        @DisplayName("Минимальные параметры: 1 km, 0.1 t, STANDARD, не срочно")
        void minimum() {
            // 1 * 0.1 * 8 = 0.8 → round → 1
            DeliveryResponse resp = calculate(1, 0.1, CargoType.STANDARD, false);
            assertThat(resp.basePrice()).isEqualTo(1L);
            assertThat(resp.totalPrice()).isEqualTo(1L);
        }

        @Test
        @DisplayName("Максимальные параметры: 5000 km, 120 t, OVERSIZED, срочно")
        void maximum() {
            // base = 5000 * 120 * 8 = 4_800_000
            // urgent = 960_000 (20%)
            // oversized = 1_200_000 (25%)
            // total = 6_960_000
            DeliveryResponse resp = calculate(5000, 120, CargoType.OVERSIZED, true);
            assertThat(resp.basePrice()).isEqualTo(4_800_000L);
            assertThat(resp.urgentSurcharge()).isEqualTo(960_000L);
            assertThat(resp.cargoTypeSurcharge()).isEqualTo(1_200_000L);
            assertThat(resp.totalPrice()).isEqualTo(6_960_000L);
        }
    }

    @ParameterizedTest(name = "{0} km × {1} t = basePrice {2}")
    @CsvSource({
            "100,  1,    800",
            "200,  5,  8000",
            "1000, 10, 80000"
    })
    @DisplayName("Параметризованный расчёт базовой цены")
    void parametrizedBasePrice(double dist, double weight, long expectedBase) {
        DeliveryResponse resp = calculate(dist, weight, CargoType.STANDARD, false);
        assertThat(resp.basePrice()).isEqualTo(expectedBase);
    }

    // ── helpers ─────────────────────────────────────────────────────────────

    private DeliveryResponse calculate(double distKm, double weightTon,
                                       CargoType cargoType, boolean isUrgent) {
        DeliveryRequest request = DeliveryRequest.builder()
                .distanceKm(distKm)
                .weightTon(weightTon)
                .cargoType(cargoType)
                .isUrgent(isUrgent)
                .build();
        return service.calculate(request);
    }
}
