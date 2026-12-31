# Test suite

Run all JUnit tests from the repository root:
```powershell
C:\Tools\apache-maven-3.9.9\bin\mvn.cmd test
```

The latest run executes **21 JUnit tests: 20 unit/edge tests and 1 full-dataset integration test**, with 0 failures, 0 errors, and 0 skipped.

`AllocationAndValidationTests` covers:
- Valid assignment, maintenance fallback, maintenance-only, overweight, and incompatible vehicle type.
- Missing/negative order and vehicle values, duplicate order and vehicle IDs.
- Nonnumeric, malformed, missing-origin, duplicate-origin, and header-only distance matrices.
- Missing route edges, empty order files, and missing vehicle headers.
- Cumulative insufficient capacity, High-before-Low priority, and same-hub preference.
- A hand-calculated five-order route-distance case.

`OptimizationIntegrationTest` loads the Competitor Beta CSVs and verifies source totals, allocation count, available vehicles, all-order and allocated-order baseline distances, capacity constraints, and comparable allocated-order improvement and proxy formulas.

`SelfTest.java` is a dependency-free assertion-based Beta regression entry point (`java -ea`); it is not included in the Maven test count. A separate live `GET /api/optimize` smoke check returned HTTP 200 against the Beta data; the compact response summary is in `run-results/api-smoke-test-result.json`.

Not covered: live traffic, enforcement of delivery windows/service duration/maximum working time, cloud deployment, load/concurrency, authentication, and production persistence. The optimized delay and on-time KPIs are estimates, not measured outcomes.
