# Ticket 11: Downloadable PDF & HTML/CSV Reports, Stream I/O & Attempt History

- **Status**: `blocked`
- **Triage Label**: `concurrency-io`
- **Blocked by**: `08, 09, 10`

## Allowed Files
- `src/main/java/com/agrelius/placementeval/io/**`
- `src/main/java/com/agrelius/placementeval/ui/history/**`
- `src/test/java/com/agrelius/placementeval/io/**`

## Java Rubric Coverage
- **Unit 2**: `ReportExporter` interface with `default`, `static`, and `private` interface methods.
- **Unit 4**: Explicit `FileInputStream`, `FileOutputStream`, `BufferedInputStream`, `BufferedOutputStream` binary stream pipelines in `PdfReportExporter`, `HtmlCsvReportExporter`, and `OfflineSnapshotStore`.
- **Unit 5**: `TreeMap<Instant, Attempt>` chronological attempt history timeline.

## Acceptance Criteria
1. Define `ReportExporter` interface (demonstrating `default`, `static`, and `private` methods) implemented by `PdfReportExporter` (using OpenPDF `Document`/`PdfWriter` + `BufferedOutputStream` over `FileOutputStream`) and `HtmlCsvReportExporter`.
2. Generate standardized multi-page PDF reports containing Candidate Profile, Composite PRI & Band, Weighted Test Breakdown, Topic Strengths/Developing/Weaknesses, Portfolio Proof Summary, Matched Company Cutoffs, and Remediation Roadmap.
3. Implement `OfflineSnapshotStore` writing and reading binary attempt snapshots via `BufferedOutputStream`/`FileOutputStream` and `BufferedInputStream`/`FileInputStream`.
4. Implement `AttemptHistoryView` backed by `TreeMap<Instant, Attempt>` with one-click Export PDF, Export HTML, and Export CSV buttons and confirmation toast.
5. Write tests verifying `%PDF-` magic header, non-empty multi-section HTML/CSV bytes, and snapshot write/read roundtrip.

## Verification Command
```powershell
.\gradlew.bat test --tests "com.agrelius.placementeval.io.*"
```
