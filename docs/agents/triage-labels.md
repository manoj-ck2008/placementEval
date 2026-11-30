# Triage Labels

Every ticket in `.scratch/placement-eval/issues/` carries one primary triage label indicating its role in the architecture:

| Label | Scope | Primary Verification |
|---|---|---|
| `domain-core` | Pure Java 21 domain models, polymorphic hierarchies, exceptions, generics, scoring algorithms | Fast in-memory JUnit 5 unit tests |
| `persistence-jdbc` | SQL migrations, seed catalogs, `PlacementRepository` seam, JDBC transactions, H2/Supabase adapters | H2 `MODE=PostgreSQL` integration tests |
| `ui-craft` | Obsidian Copper design tokens, CSS, SVG vector icons, RK4 spring physics, Snell refraction shaders, JavaFX views | Physics/shader unit tests + live desktop rendering checks |
| `concurrency-io` | Multithreaded countdown/autosave engine, byte-stream pipelines (`BufferedInputStream`/`BufferedOutputStream`), OpenPDF/HTML/CSV exporters | Thread lifecycle tests + generated file byte assertions |
| `verification-qa` | End-to-end integration tests, academic rubric traceability, packaging, live screenshot inspection | Full `./gradlew.bat check` + live GUI walkthrough |
