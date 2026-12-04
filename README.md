# P2P Digital Wallet & Ledger Engine

A backend financial ledger and peer-to-peer (P2P) money transfer engine built with **Java 21** and **Spring Boot**. Designed for financial-grade data integrity using ACID transactions, double-entry bookkeeping, optimistic locking, idempotency keys, and stateless JWT security with strict resource-ownership enforcement.

---

## Tech Stack
- **Language & Framework:** Java 21, Spring Boot, Spring Data JPA (Hibernate), Spring Validation
- **Security:** Spring Security, Stateless JWT Authentication (`jjwt`), Argon2 Password Hashing
- **Database & Migrations:** PostgreSQL 16, Flyway
- **Testing:** JUnit 5, Mockito, Spring MockMvc (End-to-End Integration & Concurrency Testing)
- **Infrastructure & Tools:** Docker Compose, Maven, Lombok, OpenAPI / Swagger UI (`springdoc-openapi`)

---

## Architecture & Key Design Decisions

- **Double-Entry Bookkeeping Ledger:** Every deposit or P2P transfer generates immutable `DEBIT` and `CREDIT` records in `ledger_entries` within a single `@Transactional` boundary, guaranteeing a verifiable and auditable balance trail.
- **Financial Precision:** All monetary amounts are stored as `NUMERIC(19, 4)` in PostgreSQL and mapped to `BigDecimal` in Java to eliminate floating-point rounding anomalies.
- **Concurrency & Double-Spend Prevention:** Optimistic locking (`@Version`) on wallet entities prevents race conditions and double-spending when concurrent transfers hit the same account simultaneously.
- **Idempotency Protection:** Mutating financial endpoints require an `Idempotency-Key` HTTP header backed by a composite primary key (`user_id`, `key_value`) in `idempotency_keys`, ensuring network retries never execute a transaction twice.
- **IDOR & Resource Ownership Enforcement:** Authenticated users are strictly validated against wallet ownership before viewing balances or initiating transfers, blocking Insecure Direct Object Reference (IDOR) attempts with `403 Forbidden`.

### Database ERD
![Database ERD](docs/erd.drawio.png)

---

## Getting Started

### Prerequisites
- **Java 21+**
- **Docker Desktop**

### Running Locally
1. **Start the PostgreSQL container** (exposed on port `5433`):
   ```bash
   docker compose up -d
   ```

2. **Run the Spring Boot application** (Flyway automatically applies database migrations on startup):
   ```bash
   ./mvnw spring-boot:run
   ```
   *(On Windows PowerShell/CMD, use `.\mvnw.cmd spring-boot:run`)*

   The API will be available at `http://localhost:8080`.
   
   Interactive API documentation (Swagger UI) is available at `http://localhost:8080/swagger-ui.html`.

---

## API Endpoints

All endpoints (except `/api/auth/**` and `POST /api/users`) require the `Authorization: Bearer <token>` header.

| Method | Endpoint | Headers | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | — | Register a new user account and receive a JWT |
| `POST` | `/api/auth/login` | — | Authenticate user and receive a JWT |
| `GET` | `/api/users/me` | `Authorization` | Retrieve the currently authenticated user's profile |
| `GET` | `/api/users/{id}` | `Authorization` | Retrieve user profile by ID (owner only) |
| `POST` | `/api/wallets` | `Authorization` | Create a new currency wallet (`ILS`, `USD`, `EUR`) |
| `GET` | `/api/wallets/{id}` | `Authorization` | Retrieve wallet details and current balance (owner only) |
| `GET` | `/api/wallets/user/{userId}` | `Authorization` | Retrieve all wallets belonging to a user (owner only) |
| `POST` | `/api/transfers/deposit` | `Authorization`, `Idempotency-Key` *(optional)* | Deposit funds into an owned wallet |
| `POST` | `/api/transfers` | `Authorization`, `Idempotency-Key` *(optional)* | Execute an atomic P2P transfer between same-currency wallets |
| `GET` | `/api/transfers/{id}` | `Authorization` | Retrieve details of a specific transfer (participant only) |
| `GET` | `/api/transfers/wallet/{walletId}` | `Authorization` | Retrieve transfer history for a specific wallet (owner only) |
| `GET` | `/api/transfers/wallet/{walletId}/ledger` | `Authorization` | Retrieve immutable double-entry ledger entries (`DEBIT`/`CREDIT`) for a wallet |
---

## Quick API Usage Example

1. **Register & Login:**
   ```bash
   curl -X POST http://localhost:8080/api/auth/register \
     -H "Content-Type: application/json" \
     -d '{"fullName": "Alice", "email": "alice@example.com", "password": "Password123!"}'

   curl -X POST http://localhost:8080/api/auth/login \
     -H "Content-Type: application/json" \
     -d '{"email": "alice@example.com", "password": "Password123!"}'
   ```

2. **Create a Wallet & Deposit Funds:**
   ```bash
   curl -X POST http://localhost:8080/api/wallets \
     -H "Authorization: Bearer <JWT_TOKEN>" \
     -H "Content-Type: application/json" \
     -d '{"currency": "ILS"}'

   curl -X POST http://localhost:8080/api/transfers/deposit \
     -H "Authorization: Bearer <JWT_TOKEN>" \
     -H "Idempotency-Key: 550e8400-e29b-41d4-a716-446655440000" \
     -H "Content-Type: application/json" \
     -d '{"targetWalletId": 1, "amount": 1000.00, "currency": "ILS"}'
   ```

---

## Testing

The test suite covers three distinct verification layers against a real PostgreSQL instance:

- **Unit Tests (`TransferServiceTest`):** Validates core transfer rules, insufficient balance handling, currency mismatch rejection, and self-transfer prevention.
- **Concurrency Tests (`TransferConcurrencyTest`):** Simulates multi-threaded concurrent transfers to verify optimistic locking (`@Version`) behavior under contention.
- **End-to-End Integration Tests (`P2PWalletIntegrationTest`):** Exercises full HTTP user journeys through `MockMvc`—registration, JWT login, wallet creation, deposits, P2P transfers, idempotency replay, and ownership enforcement.
