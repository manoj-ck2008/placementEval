# ADR 0002: Raw JDBC Repository Seam with Supabase PostgreSQL and H2 Adapters

## Status
Accepted

## Context
The application must demonstrate authentic JDBC connectivity, normalized relational schema design, explicit transactions, complex analytical SQL queries, and validation against Supabase PostgreSQL, while also remaining runnable offline and deterministically testable in CI/TDD without requiring live network credentials.

## Decision
1. **Single Repository Seam**: Define `PlacementRepository` in `com.agrelius.placementeval.persistence` as the sole persistence interface consumed by authentication, assessment, portfolio, matcher, leaderboard, and admin services.
2. **Dual JDBC Adapters over Shared SQL**:
   - **Supabase PostgreSQL Adapter**: Connects via `org.postgresql:postgresql` (`sslmode=require`) using `.env` / environment properties (`SUPABASE_DB_URL`, `SUPABASE_DB_USER`, `SUPABASE_DB_PASSWORD`).
   - **Embedded H2 Adapter**: Connects via `com.h2database:h2` in PostgreSQL compatibility mode (`MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH`) when `PLACEMENTEVAL_MODE=h2` or `--offline` is active.
3. **Portable SQL Migrations**: Author `V001__initial_schema.sql` (11 normalized tables, foreign keys, indexes, and analytical views) and `V002__seed_catalog.sql` in strict PostgreSQL-compatible DDL/DML supported natively by both PostgreSQL 15+ and H2 `MODE=PostgreSQL`. Also bundle `db/setup_supabase.sql` for one-click Supabase SQL Editor provisioning.
4. **Explicit JDBC Hygiene**: All queries use `PreparedStatement` with bound parameters, `DatabaseMetaData` migration checks, `synchronized` connection pool management (`JdbcConnectionPool`), and explicit `setAutoCommit(false)` / `commit()` / `rollback()` transaction boundaries around multi-table writes (such as saving an `Attempt`, its `AttemptResponse` rows, and its `AttemptTopicMetric` rows atomically).

## Consequences
- Offline mode and JUnit 5 integration tests exercise the exact same SQL queries, foreign-key constraints, views, and transaction rollback paths as production Supabase PostgreSQL.
- Switching between local H2 and live Supabase requires only setting `PLACEMENTEVAL_MODE=postgres` and `.env` credentials.
