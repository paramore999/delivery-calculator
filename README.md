# Delivery Calculator

REST API для расчёта стоимости доставки грузов. Тестовое задание — [Coube](https://coube.kz).

## Быстрый старт

```bash
# Собрать и запустить
./gradlew bootRun

# Запустить тесты
./gradlew test
```

Сервер запустится на `http://localhost:8080`.

## API

### `POST /api/delivery/calculate`

**Запрос:**

```json
{
  "distanceKm": 450,
  "weightTon": 12.5,
  "cargoType": "FRAGILE",
  "isUrgent": true
}
```

| Поле        | Тип     | Ограничения              |
|-------------|---------|--------------------------|
| distanceKm  | number  | 1 – 5 000                |
| weightTon   | number  | 0.1 – 120                |
| cargoType   | string  | STANDARD, FRAGILE, OVERSIZED |
| isUrgent    | boolean | обязателен               |

**Ответ `200 OK`:**

```json
{
  "basePrice": 45000,
  "urgentSurcharge": 9000,
  "cargoTypeSurcharge": 4500,
  "totalPrice": 58500,
  "currency": "KZT"
}
```

**Ошибка валидации `400 Bad Request`:**

```json
{
  "status": 400,
  "error": "Validation Failed",
  "messages": ["distanceKm: должен быть не более 5000"],
  "timestamp": "2024-04-09T10:00:00Z"
}
```

## Формула расчёта

```
basePrice          = distanceKm × weightTon × 8
urgentSurcharge    = isUrgent  ? basePrice × 0.20 : 0
cargoTypeSurcharge = basePrice × ставка(cargoType)
totalPrice         = basePrice + urgentSurcharge + cargoTypeSurcharge
```

Ставки по типу груза: `STANDARD` — 0%, `FRAGILE` — 10%, `OVERSIZED` — 25%.

## Структура проекта

```
src/
├── main/java/kz/coube/delivery/
│   ├── config/
│   │   └── TariffProperties.java   # тарифные ставки из application.yml
│   ├── controller/
│   │   └── DeliveryController.java # тонкий контроллер, только HTTP
│   ├── dto/
│   │   ├── DeliveryRequest.java    # входной DTO + Bean Validation
│   │   ├── DeliveryResponse.java   # выходной DTO
│   │   └── ErrorResponse.java      # унифицированный формат ошибок
│   ├── exception/
│   │   └── GlobalExceptionHandler.java
│   ├── model/
│   │   └── CargoType.java          # enum типов груза
│   └── service/
│       └── DeliveryCalculatorService.java  # вся бизнес-логика здесь
└── test/java/kz/coube/delivery/service/
    └── DeliveryCalculatorServiceTest.java  # JUnit 5, без Spring-контекста
```

---

## Архитектурный вопрос: тарифы в БД с редактированием через админку

Текущая архитектура намеренно построена так, чтобы этот переход был хирургическим — без переписывания бизнес-логики.

**Что изменится в модели данных.** Появится таблица `tariff_rates` со строками вида `(cargo_type, surcharge_rate, valid_from, valid_to, created_by)`. Версионирование через `valid_from/valid_to` даёт аудит и возможность планировать изменение тарифов наперёд. Рядом — таблица `base_rate_history` для базовой ставки за км·тонну. Миграция через Flyway, индексы на `cargo_type` и `valid_from` — эти поля будут в WHERE при каждом расчёте.

**Что изменится в коде.** Интерфейс `TariffProvider` (или сам `TariffProperties`) заменяется реализацией, которая читает актуальные ставки из репозитория. Кэш через Spring Cache + Caffeine с TTL ~60 секунд: тарифы не меняются каждую секунду, но и держать устаревшие данные часами нельзя. `DeliveryCalculatorService` не меняется ни на строчку — он работает с абстракцией, а не с источником данных. Появится отдельный `AdminTariffController` под Spring Security с ролью `ROLE_ADMIN`: CRUD-операции над тарифными строками + эндпоинт для принудительного сброса кэша.

**Что важно не упустить.** Нельзя позволять изменению тарифа «переписывать» уже выставленные счета — поэтому `DeliveryOrder` должен хранить снапшот применённых ставок (`applied_base_rate`, `applied_surcharges` в JSONB). Это классическая проблема «исторических цен» в e-commerce, и в логистике она ничуть не мягче. Второй момент — транзакционность активации: при переключении на новый тарифный план нужна оптимистичная блокировка, чтобы конкурентные расчёты не «поймали» промежуточное состояние.

## Технологии

- Java 17, Spring Boot 3.2
- Gradle (Kotlin DSL-ready)
- Lombok, Bean Validation
- JUnit 5 + AssertJ (тесты без Spring-контекста)
