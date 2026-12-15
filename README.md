# marketplace-wallet

Сервис кошелька маркетплейса скинов CS. Хранит доступный и замороженный баланс пользователя и историю транзакций.

## Возможности

- Создание кошелька (идемпотентно).
- Пополнение (`deposit`) и вывод (`withdraw`).
- Заморозка средств под сделку (`hold`) и зачисление продавцу (`complete`).
- Проверка JWT на всех эндпоинтах.

## Модель кошелька

`Wallet` (`wallets`): `id`, `userId` (unique), `availableBalance`, `heldBalance`, `status` (`ACTIVE`/`BLOCKED`/`CLOSED`), таймстемпы. `totalBalance = available + held` вычисляется в `WalletMapper`.

Операции:

```
deposit  → available ↑
withdraw → available ↓
hold     → buyer: available ↓, held ↑
complete → seller: held ↓, available ↑
```

## Эндпоинты (`WalletController`, `/user`)

| Метод | Путь (через Gateway) | Описание |
|---|---|---|
| POST | `/api/v1/wallets/user` | Создать кошелёк (идемпотентно) |
| GET | `/api/v1/wallets/user` | Получить свой кошелёк |
| POST | `/api/v1/wallets/user/deposit` | Пополнение |
| POST | `/api/v1/wallets/user/withdraw` | Вывод |
| POST | `/api/v1/wallets/user/hold` | Заморозка под сделку |
| POST | `/api/v1/wallets/user/complete/{sellerId}` | Зачисление продавцу |

`userId` берётся из JWT, а не из пути.

## Модель данных

- `wallets`: `id`, `user_id`, `available_balance`, `held_balance`, `status`, `created_at`, `updated_at`.
- `transactions`: `id`, `wallet_id`, `type`, `amount`, `status`, `deal_id`, `operation_id`, `description`, `created_at`, `updated_at`; unique `(deal_id, type)`.

Для исторических записей сохранены типы `REFUND`/`RELEASE`/`FEE`, но отдельные эндпоинты для них не реализованы.

## Защита операций

- Пессимистичная блокировка `findByUserIdForUpdate` в `hold` и `complete`.
- Идемпотентность deposit/withdraw/hold/complete через `existsByDealIdAndType` и unique-индекс; withdraw проверяет тип `WITHDRAW`.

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
