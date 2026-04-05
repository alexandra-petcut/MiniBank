# MiniBank

A banking REST API built with Spring Boot 4 and Java 25. It handles accounts, money transfers, transaction history, and currency conversions, with business rules you'd expect from a real banking system — SEPA validation, daily transfer limits, idempotent requests, and proper concurrency control.

## Tech Stack

- **Java 25** / **Spring Boot 4.0.3**
- **Spring Data JPA** with H2 in-memory database
- **Lombok** for reducing boilerplate
- **Commons Validator** for IBAN validation
- **Jakarta Validation** for request validation

## Features

- Create and manage bank accounts (checking and savings)
- Transfer money between accounts with automatic currency conversion
- Full transaction history per account
- Multi-currency support (RON, EUR, USD, GBP) with configurable exchange rates
- SEPA compliance — transfers only between SEPA member countries
- Daily transfer limits on savings accounts (5,000 EUR equivalent)
- Idempotency keys to safely retry transfers
- Pessimistic locking with deterministic lock ordering to prevent deadlocks
- Pagination and filtering on all list endpoints

## API Endpoints

### Accounts

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/accounts` | Create a new account |
| `GET` | `/api/accounts/{id}` | Get account details |
| `GET` | `/api/accounts` | List all accounts (paginated) |
| `GET` | `/api/accounts/{id}/transactions` | Get account transactions (paginated) |

### Transfers

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/transfers` | Create a new transfer |
| `GET` | `/api/transfers/{id}` | Get transfer details |
| `GET` | `/api/transfers` | List transfers (filterable by IBAN, date range) |

### Exchange Rates

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/exchange-rates` | Get current exchange rates |

## Getting Started

### Prerequisites

- Java 25
- Maven 3.9+

### Run

```bash
mvn spring-boot:run
```

The app starts on port 8080. Check it's running:

```bash
curl http://localhost:8080/actuator/health
# {"status":"UP"}
```

### Build

```bash
mvn clean package
```

### Run Tests

```bash
mvn test
```

## Project Structure

```
ro.axonsoft.eval.minibank
├── config/          # Exchange rate configuration
├── controller/      # REST controllers
├── exception/       # Custom exceptions + global handler
├── model/
│   ├── dto/         # Request/response DTOs
│   └── ...          # JPA entities and enums
├── repository/      # Spring Data JPA repositories
├── service/         # Business logic
└── MinibankApplication.java
```

## How Transfers Work

1. Both IBANs are validated for SEPA membership
2. Source and target accounts are locked in deterministic order (by IBAN) to prevent deadlocks
3. If the accounts have different currencies, the amount is converted through RON using configured exchange rates
4. Savings accounts are checked against the daily transfer limit (5,000 EUR equivalent)
5. Balances are updated and transactions are recorded on both sides
6. If an idempotency key was provided and already exists, the original response is returned

## Currency Conversion

Exchange rates are defined in `exchange-rates.yml` relative to RON:

| Currency | Rate to RON |
|----------|-------------|
| EUR | 4.97 |
| USD | 4.56 |
| GBP | 5.73 |
| RON | 1.00 |

Cross-currency conversion goes through RON: `convertedAmount = amount * (sourceRate / targetRate)`.

## Database

Uses H2 in-memory — data resets on each restart. The H2 console is available at `/h2-console` during development:

- JDBC URL: `jdbc:h2:mem:minibank`
- Username: `sa`
- Password: *(empty)*

A system bank account is seeded on startup for deposit and withdrawal operations.

## API Testing

A Postman collection (`MiniBank.postman_collection.json`) is included in the repository for manual testing.

## Error Handling

All errors follow a consistent format:

```json
{
  "status": "REJECTED",
  "message": "Descriptive error message"
}
```

| Status Code | Meaning |
|-------------|---------|
| 400 | Business rule violation (insufficient funds, invalid IBAN, limit exceeded, etc.) |
| 404 | Account or transfer not found |
| 409 | Conflict (duplicate IBAN, duplicate idempotency key with different parameters) |
