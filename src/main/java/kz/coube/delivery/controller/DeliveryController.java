package kz.coube.delivery.controller;

import jakarta.validation.Valid;
import kz.coube.delivery.dto.DeliveryRequest;
import kz.coube.delivery.dto.DeliveryResponse;
import kz.coube.delivery.service.DeliveryCalculatorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST-контроллер расчёта стоимости доставки.
 *
 * <p>Контроллер намеренно тонкий: только приём запроса, делегирование сервису
 * и возврат ответа. Никакой бизнес-логики здесь нет — это позволяет тестировать
 * сервис без запуска Spring-контекста.</p>
 */
@RestController
@RequestMapping("/api/delivery")
@RequiredArgsConstructor
public class DeliveryController {

    private final DeliveryCalculatorService calculatorService;

    /**
     * Рассчитывает стоимость доставки по входным параметрам.
     *
     * @param request параметры доставки (валидируются через Bean Validation)
     * @return детализированная стоимость с разбивкой по надбавкам
     */
    @PostMapping("/calculate")
    public ResponseEntity<DeliveryResponse> calculate(@Valid @RequestBody DeliveryRequest request) {
        DeliveryResponse response = calculatorService.calculate(request);
        return ResponseEntity.ok(response);
    }
}
