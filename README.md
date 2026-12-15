# marketplace-wallet

Сервис кошелька для маркетплейса скинов CS. Реализует escrow-модель с разделением баланса на доступный (`available`) и замороженный (`held`).

## Назначение

- Создание кошелька пользователя.
- Пополнение (`deposit`) и вывод (`withdraw`).
- Заморозка средств под сделку (`hold`) и зачисление продавцу (`complete`).
- Регистрация в Eureka, проверка JWT на всех эндпоинтах.

## Стек

- Java 21, Spring Boot 4.1.1, Spring Cloud 2025.1.3
- Spring Data JPA / Hibernate, MySQL 8.4
- Spring Security + JJWT 0.12.5
- Eureka Client, OpenFeign, Resilience4j (подключены, но не используются)
- Spring Kafka (конфигурация есть, продюсеров/консьюмеров нет)
- `com.adelok:marketplace-common:1.0.1` (общий обработчик ошибок)

## Модель кошелька

Кошелёк (`Wallet`, таблица `wallets`) хранит два баланса:

- `availableBalance` — доступно для вывода и новых сделок.
- `heldBalance` — заморожено под активные сделки.

`totalBalance = available + held` (вычисляется, не хранится).

Поля `Wallet`: `id`, `userId` (unique), `availableBalance`, `heldBalance`, `status` (`ACTIVE`/`BLOCKED`/`CLOSED`), `createdAt`, `updatedAt`.

> В README ранее упоминалось поле `currency` — в сущности его нет.

## Жизненный цикл escrow (реализованная часть)

```
deposit   → available ↑
withdraw  → available ↓
hold      → buyer: available ↓, held ↑
complete  → seller: held ↓, available ↑
```

> Операции `release` и `refund` **не реализованы** (enum `TransactionType.RELEASE/REFUND` и DTO `ReleaseRequest`/`RefundRequest` существуют, но не используются).

## Эндпоинты

Базовый путь контроллера — `/user` (userId берётся из JWT-токена, а не из пути).

| Метод | Путь (внутренний) | Путь через Gateway | Описание |
|---|---|---|---|
| POST | `/user` | `/api/v1/wallets/user` | Создать кошелёк (идемпотентно) |
| GET | `/user` | `/api/v1/wallets/user` | Получить свой кошелёк |
| POST | `/user/deposit` | `/api/v1/wallets/user/deposit` | Пополнение |
| POST | `/user/withdraw` | `/api/v1/wallets/user/withdraw` | Вывод |
| POST | `/user/hold` | `/api/v1/wallets/user/hold` | Заморозка под сделку |
| POST | `/user/complete/{sellerId}` | `/api/v1/wallets/user/complete/{sellerId}` | Зачисление продавцу |

Все эндпоинты требуют `Authorization: Bearer <JWT>`.

## Модель данных

### wallets
- `id` (UUID, PK), `user_id` (UUID, unique, not null)
- `available_balance`, `held_balance` (BigDecimal, default 0)
- `status` (enum STRING, default ACTIVE)
- `created_at`, `updated_at`

### transactions
- `id` (UUID, PK), `wallet_id` (UUID)
- `type` (`DEPOSIT`/`WITHDRAW`/`HOLD`/`RELEASE`/`REFUND`/`COMPLETE`/`FEE`)
- `amount` (BigDecimal), `status` (`PENDING`/`FAILED`/`COMPLETED`/`CANCELLED`/`TIMEOUT`)
- `deal_id` (UUID, nullable), `operation_id` (UUID, nullable), `description`
- unique index `(deal_id, type)` — защита от двойных операций по сделке

## Защита от ошибок

- **Race conditions**: `findByUserIdForUpdate` с `@Lock(PESSIMISTIC_WRITE)` — пессимистичная блокировка при мутирующих операциях.
- **Идемпотентность**: `existsByDealIdAndType(...)` и `existsByOperationIdAndType(...)` перед операцией; unique-индекс на `(deal_id, type)`.

## Безопасность

`SecurityConfig`: stateless, CSRF/отключены, `/v3/api-docs/**` и `/swagger-ui/**` — открыты, всё остальное — `authenticated()`. `JwtAuthFilter` парсит JWT, principal = `userId` из токена.

## Конфигурация (`application.yaml`)

| Параметр | Значение |
|---|---|
| `server.port` | `6767` |
| БД | `${DB_NAME:wallet_db}` на `${DB_HOST:localhost}:${DB_PORT:3306}` |
| `jwt.secret` | `${JWT_SECRET}` |
| Eureka | `${EUREKA_HOST:localhost}:${EUREKA_PORT:8761}` |
| Kafka | `${KAFKA_HOST:localhost}:${KAFKA_PORT:9092}` (настроен, не используется) |

## Запуск

Локально:

```bash
mvn spring-boot:run
```

В Docker (из `marketplace-infra`):

```bash
docker compose up --build wallet
```

## Известные расхождения и TODO

- **Нестыковка путей с order-service**: `WalletClient` из `marketplace-order` вызывает `/user/{userId}/deposit`, `/user/{userId}/withdraw` и т.д., но реальные пути контроллера — `/user/deposit`, `/user/withdraw` (без `{userId}`, userId из JWT). Feign-вызовы order→wallet в текущем виде не совпадут по пути.
- `release`/`refund` заявлены, но не реализованы.
- Баг в `withdraw`: идемпотентность проверяется по типу `DEPOSIT`, а не `WITHDRAW`.
- `complete` принимает `tokenUserId`, но не использует его (нет проверки, что вызывающий — покупатель).
- Поле `description` из DTO не записывается в транзакцию.
- Kafka/Feign/Resilience4j подключены, но не используются.
- `JwtAuthFilter` проглатывает исключения парсинга без логирования.
