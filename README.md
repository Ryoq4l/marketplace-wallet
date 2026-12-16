# marketplace-wallet

Сервис кошелька маркетплейса скинов CS. Отвечает за баланс пользователя, пополнение/списание средств и историю транзакций.

## Возможности

- Создание кошелька (идемпотентно).
- Пополнение (`deposit`) и списание (`withdraw`).
- Проверка JWT на всех эндпоинтах.

## Модель кошелька

`Wallet` (`wallets`): `id`, `userId` (unique), `availableBalance`, `status` (`ACTIVE`/`BLOCKED`/`CLOSED`), таймстемпы.

Операции:

```
deposit  → available ↑
withdraw → available ↓
```

## Эндпоинты (`WalletController`, `/user`)

| Метод | Путь (через Gateway) | Описание |
|---|---|---|
| POST | `/api/v1/wallets/user` | Создать кошелёк (идемпотентно) |
| GET | `/api/v1/wallets/user` | Получить свой кошелёк |
| POST | `/api/v1/wallets/user/deposit` | Пополнение |
| POST | `/api/v1/wallets/user/withdraw` | Списание |

`userId` берётся из JWT, а не из пути.

## Модель данных

- `wallets`: `id`, `user_id`, `available_balance`, `status`, `created_at`, `updated_at`.
- `transactions`: `id`, `wallet_id`, `type`, `amount`, `status`, `deal_id`, `operation_id`, `description`, `created_at`, `updated_at`; unique `(deal_id, type)`.

## Защита операций

- Идемпотентность `deposit`/`withdraw` через `existsByDealIdAndType` / `existsByOperationIdAndType` и unique-индекс `(deal_id, type)`.
- `withdraw` проверяет достаточность `availableBalance` и идемпотентность по типу `WITHDRAW`.

## Стек и конфигурация

- Java 21, Spring Boot 4.1.1, Spring Cloud 2025.1.3, Spring Security + JJWT, JPA/MySQL, Eureka Client.
- `server.port`: `6767`.
- БД: `${DB_NAME:wallet_db}` на `${DB_HOST:localhost}:${DB_PORT:3306}`.
- `jwt.secret`: `${JWT_SECRET}`.
- Eureka: `${EUREKA_HOST:localhost}:${EUREKA_PORT:8761}`.

## Запуск

```bash
mvn spring-boot:run
```

В Docker (из `marketplace-infra`):

```bash
docker compose up --build wallet
```
