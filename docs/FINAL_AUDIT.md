# Final audit

The project submission workbook was completed by filling Activities 1-12, adding evidence tables and an architecture flow, and entering references in the submission evidence table. The original workbook prompts and tables were preserved. The source Beta dataset workbook remains unchanged.

`SupportiveDocx/Minor Project (Software Dev)-Project Workbook Upload_ Submission.docx`

Original submission workbook SHA-256 before completion: `881E3300DC7462369E6B38E46D22E8C13098B066FE03C27B47F2D49E915BF1CA`

## Initial implementation inventory

### Modified files

- `Dockerfile`
- `README.md`
- `docs/TEST_REPORT.md`
- `src/main/java/com/logismart/App.java`
- `src/main/java/com/logismart/DeliveryOptimizer.java`
- `src/main/java/com/logismart/service/DataLoader.java`
- `.gitignore`
- `tests/SelfTest.java`

### Created application and build files

- `pom.xml`
- `docker-compose.yml`
- `web/package.json`
- `web/package-lock.json`
- `web/vite.config.js`
- `web/index.html`
- `web/src/main.jsx`
- `web/src/style.css`
- `web/README.md`
- `src/main/resources/web/dist/index.html`
- `src/main/resources/web/dist/assets/index-C5fvItRK.css`
- `src/main/resources/web/dist/assets/index-Jxya0bo5.js`
- `src/main/README.md`
- `src/main/java/com/logismart/model/Order.java`
- `src/main/java/com/logismart/model/Vehicle.java`
- `src/main/java/com/logismart/model/AllocationResult.java`
- `src/main/java/com/logismart/model/UnallocatedOrder.java`
- `src/main/java/com/logismart/constants/AppConstants.java`
- `src/main/java/com/logismart/util/CsvUtils.java`
- `src/main/java/com/logismart/service/DataLoader.java`
- `src/main/java/com/logismart/service/Validator.java`
- `src/main/java/com/logismart/service/AllocationService.java`
- `src/main/java/com/logismart/service/RouteOptimizer.java`
- `src/main/java/com/logismart/service/KpiService.java`

### Created data and test files

- `data/Competitor_Beta_Delivery_Orders.csv`
- `data/Competitor_Beta_Vehicle_Master.csv`
- `data/Competitor_Beta_Zone_Distance_Matrix.csv`
- `tests/AllocationAndValidationTests.java`
- `tests/OptimizationIntegrationTest.java`
- `tests/README.md`

### Created documentation and diagrams

- `docs/SCHEMA_RECONCILIATION.md`
- `docs/WORKBOOK_FILL_GUIDE.md`
- `docs/FINAL_AUDIT.md`
- `docs/system-architecture.mmd`
- `docs/use-case.mmd`
- `docs/data-ingestion-validation.mmd`
- `docs/allocation-routing-sequence.mmd`
- `docs/deployment.mmd`
- `docs/data-model.mmd`

### Initial evidence

- `run-results/beta-run-output.txt`
- `run-results/core-regression-test-output.txt`
- `run-results/api-smoke-test-result.json`
- `target/surefire-reports/com.logismart.tests.AllocationAndValidationTests.txt`

The original `evidence/` directory was renamed to `run-results/`.

## Current verification and updates

### Data and KPI scope

The three `data/Competitor_Beta_*.csv` files were compared cell-by-cell with the matching sheets in `SupportiveDocx/Competitor Beta Dataset.xlsx`. Headers and cells match. The source contains 1,800 delivery orders, 52 vehicles (47 available and 5 in maintenance), and a 12×12 distance matrix. Order IDs are unique; status counts are 1,222 On Time, 487 At Risk, and 91 Delayed.

The full-order baseline distance is 77,598.98 km. The optimizer allocates 154 orders under its current vehicle-type, availability, capacity, and route-data checks. For those same allocated orders, baseline distance is 6,503.17 km and reconstructed optimized distance is 4,396.98 km (32.39% lower). Cost comparison is also for allocated orders. Optimized delay and on-time rate are estimates, not measured outcomes.

### Tests and runtime

The latest Maven run completed 21 JUnit tests with 0 failures, 0 errors, and 0 skipped. The Vite production build completed, and `GET /api/optimize` returned HTTP 200. The `run-project.bat` launcher checks prerequisites, builds the UI, runs Maven tests, and starts the app. It leaves unrelated port listeners running and chooses an available fallback port when its default is occupied.

### Documentation and dashboard

- The data model, deployment, and use-case diagrams now describe the Java runtime structures, single-container deployment, actual allocation/routing flow, and known constraints.
- The dashboard is branded SDRROS and includes the student details, repository, profile links, and footer.
- Vehicle selection filters route plans by vehicle; the API currently returns 47 route plans with no duplicate vehicle IDs.
- Order and fleet data are read-only; the current API has no create or edit endpoints.
- The dashboard uses Leaflet with OpenStreetMap tiles and a clearly labeled illustrative route preview. The CSVs have no hub/zone coordinates, so the preview is not an actual optimized route. OSM tile loading requires browser internet access and attribution; no map API key is required.

### Known limitations

Delivery windows, service time, existing estimated time, `Distance_Km`, and maximum working minutes are not enforced. The route method is nearest-neighbour and is not globally optimal. No production cloud deployment, live traffic, authentication, persistence, or load/concurrency test is claimed.
