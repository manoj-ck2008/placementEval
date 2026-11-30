# Ticket 03: JDBC Persistence Seam, SQL Migrations & Dual Adapters

- **Status**: `blocked`
- **Triage Label**: `persistence-jdbc`
- **Blocked by**: `01`

## Allowed Files
- `src/main/java/com/agrelius/placementeval/persistence/**`
- `src/main/resources/db/migrations/**`
- `src/test/java/com/agrelius/placementeval/persistence/**`

## Java Rubric Coverage
- **JDBC & Database (6/6)**: JDBC connectivity, normalized 11-table schema with FKs, CRUD via `PreparedStatement`, explicit `setAutoCommit(false)`/`commit()`/`rollback()` transactions, `DatabaseMetaData` migration checks, `synchronized` `JdbcConnectionPool`, complex SQL joins and window functions.
- **Unit 3**: Wrapping SQL failures in `DatabaseConnectionException` and `DuplicateAttemptException`.

## Acceptance Criteria
1. Implement `DatabaseConfig` loading `.env` / environment variables (`PLACEMENTEVAL_MODE=h2|postgres`, `SUPABASE_DB_URL`, `SUPABASE_DB_USER`, `SUPABASE_DB_PASSWORD`) with SSL support for Supabase and `MODE=PostgreSQL` for H2.
2. Implement `JdbcConnectionPool` (`AutoCloseable`, `synchronized` borrow/release) and `SchemaMigrationRunner` using `DatabaseMetaData` to apply `V001__initial_schema.sql` and `V002__seed_catalog.sql` idempotently.
3. Define `PlacementRepository` interface seam covering Users, Questions (with options), Assessment Blueprints, Attempts (atomic save of attempt + responses + topic metrics), Portfolio Projects, Companies/Roles/Cutoffs, Leaderboard queries, and Cohort Weakness Heatmap queries.
4. Implement `JdbcPlacementRepository` using parameterized `PreparedStatement` and explicit JDBC transactions (`rollback()` verified via injected failure test).
5. Verify full CRUD, foreign keys, `DENSE_RANK()` leaderboard query, and company cutoff gap SQL query against H2 `MODE=PostgreSQL`.

## Verification Command
```powershell
.\gradlew.bat test --tests "com.agrelius.placementeval.persistence.*"
```
