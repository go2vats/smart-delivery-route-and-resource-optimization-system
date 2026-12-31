# Smart Delivery Route and Resource Optimization System (SDRROS)

| Project details | Information |
|---|---|
| **Project** | `MSDS-MINOR-OPT-001` |
| **Client** | LogiSmart India |
| **Student** | Niraj Kumar |
| **E No.** | `O25MSD110251` |
| **Program / batch** | M.Sc (Data Science)-V2 |

This Java 17/Maven application validates, allocates and routes deliveries using the supplied Competitor Beta operational dataset. Its standalone React dashboard is built with Vite and served by the Java HTTP API, with modular services, JUnit tests and Docker/Compose deployment files.

## Dashboard screenshot

![Running dashboard with the Mumbai OpenStreetMap route preview](output/Dashboard.png)

## Dataset status

Competitor Alpha was not supplied. Competitor Beta is the primary dataset and is documented as the primary evidence source. The project submission workbook in `SupportiveDocx` was completed; the source Beta dataset workbook remains unchanged.

## Requirements and versions

| Component | Required / used version | Notes |
|---|---|---|
| Java JDK | 17 or newer | Java 17 is the Maven compiler target and Docker runtime. A JDK is needed to build and test. |
| Apache Maven | Maven 3.x; 3.9.9 used by the Windows launcher fallback | `mvn` or `mvn.cmd` must be on `PATH`, unless installed at `C:\Tools\apache-maven-3.9.9`. |
| Node.js | 18 or newer | npm is required and normally installed with Node.js. |
| React / React DOM | 18.3.1 | Web UI runtime dependencies. |
| Vite | 6.4.6 | Web development server and production bundler. |
| Leaflet | 1.9.4 or compatible `^1.9.4` | Interactive map library; OpenStreetMap supplies the basemap tiles. |
| JUnit Jupiter | 5.11.4 | Test dependency managed by Maven. |
| Docker (optional) | Docker Engine/Desktop with Compose | Only needed for the container workflow below. |

The application version is **1.0.0** (`pom.xml`). Install dependencies from the lockfile with `npm ci`; no separate Google Maps API key is required. The embedded OpenStreetMap tiles require an internet connection in the user's browser.

## Run locally (Windows)

The easiest path is the repository's launcher. From the repository root in PowerShell:

```powershell
.\run-project.bat
```

The launcher checks Java, Node.js, Maven, the Beta CSVs and port availability; runs `npm ci` and the Vite production build; runs Maven tests and packages the application; starts the Java server; then checks `GET /api/optimize` before reporting the URL. It opens the browser by default.

- Default URL and port: `http://localhost:8080`.
- If port 8080 belongs to another service, the default launcher leaves that service running and tries the first free port from 8081 through 8090.
- To request a specific port, run `.\run-project.bat 8090`. If another service already owns that explicitly requested port, the launcher exits rather than stopping the unrelated process.
- To skip automatic browser launch: `$env:OPEN_BROWSER = "0"; .\run-project.bat`. Remove the setting afterward with `Remove-Item Env:OPEN_BROWSER`.
- The launcher starts Java in a separate console window titled **Smart Delivery Route Optimization**. Stop it by pressing `Ctrl+C` in that Java console or closing that console window.

### Build, test, and run manually

Run these commands from the repository root. Maven must be available as `mvn`:

```powershell
Push-Location .\web
npm ci
npm run build
Pop-Location

mvn test
mvn package
java -Dport=8080 -Ddata.dir=data -cp target\classes com.logismart.App
```

The final Java command runs in the foreground; press `Ctrl+C` in that terminal to stop it. `mvn package` also runs the test phase, so the separate `mvn test` is optional if you only need one validation/build pass. The Vite build writes production UI assets to `src/main/resources/web/dist`, which Maven includes in the Java application.

### Frontend development

Start the Java API on port 8080 in one terminal. In another terminal:

```powershell
Push-Location .\web
npm ci
npm run dev
Pop-Location
```

Open the Vite URL printed in the terminal (normally `http://127.0.0.1:5173`). Vite proxies `/api` calls to `http://localhost:8080`. Stop the dev server with `Ctrl+C`.

## Run with Docker Compose

With Docker Engine/Desktop and Compose available:

```powershell
docker compose up --build -d
docker compose logs -f
```

Open `http://localhost:8080`. Stop and remove the Compose service and network with:

```powershell
docker compose down
```

The container exposes port 8080 and uses the `data` directory copied into the image. If port 8080 is already in use, change the host side of the `ports` mapping in `docker-compose.yml` (for example, `"8090:8080"`), then browse to that host port.

## Configuration and API

| Setting | Default | Description |
|---|---|---|
| Java system property `-Dport` | `8080` | HTTP server port. |
| Java system property `-Ddata.dir` | `data` | Directory containing the CSV inputs. Relative paths resolve from the process working directory. |
| Launcher environment variable `OPEN_BROWSER` | `1` | Set to `0` to prevent `run-project.bat` from opening the browser. |
| Docker environment `PORT` | `8080` | Container startup port; Compose currently sets the app to 8080. |

The Java server serves the dashboard at `GET /` and optimization JSON at `GET /api/optimize`. The endpoint recomputes the result from the configured CSVs. The current prototype has no create/update API; order and vehicle UI forms are read-only.

The data directory should contain all three files from one dataset:

- `Competitor_Beta_Delivery_Orders.csv`
- `Competitor_Beta_Vehicle_Master.csv`
- `Competitor_Beta_Zone_Distance_Matrix.csv`

When all three Beta files exist, the application uses them. Otherwise, it uses the three `*_Sample.csv` files in the same directory. To use a different data directory, pass an absolute path, for example:

```powershell
java -Dport=8090 -Ddata.dir="D:\delivery-data" -cp target\classes com.logismart.App
```

## Architecture

```mermaid
flowchart LR
    Browser["Browser / React dashboard"] -->|"GET / (HTML, JS, CSS)"| Server["Java HTTP server"]
    Browser -->|"GET /api/optimize"| Server
    Server --> UI["Packaged Vite assets<br/>src/main/resources/web/dist"]
    Server --> API["/api/optimize handler"]
    API --> Optimizer["DeliveryOptimizer"]
    Optimizer --> Orders["Orders CSV"]
    Optimizer --> Vehicles["Vehicle master CSV"]
    Optimizer --> Matrix["Zone distance matrix CSV"]
    Optimizer -->|"JSON response via HTTP server"| Browser
    Browser -->|"HTTPS map tile requests"| OSM["OpenStreetMap tile service"]
```

The dashboard's Leaflet map includes a red, directional illustrative route preview around Mumbai. It is not an optimized route from the dataset: the CSV has hub/zone names and a distance matrix but no latitude/longitude coordinates. Actual route lines and delivery markers cannot be plotted accurately until coordinates are supplied.

## Dataset mapping

| Workbook field | Java model | Source |
|---|---|---|
| Order_ID | `Order.id` | Delivery Orders |
| Origin_Hub | `Order.originHub` | Delivery Orders |
| Destination_Zone | `Order.zone` | Delivery Orders |
| Package_Weight_Kg | `Order.weightKg` | Delivery Orders |
| Priority | `Order.priority` | Delivery Orders |
| Required_Vehicle_Type | `Order.vehicleType` | Delivery Orders |
| Existing_Planned_Distance_Km | `Order.baselineDistanceKm` | Delivery Orders |
| Delay_Min / Delivery_Status | `Order.delayMin / deliveryStatus` | Delivery Orders |
| Vehicle_ID / Hub / Vehicle_Type | `Vehicle` fields | Vehicle Master |
| Capacity_Kg / Cost_per_Km_INR / Availability / Max_Working_Minutes | `Vehicle` fields | Vehicle Master |
| From / To | `Map<String, Map<String, Double>>` | Zone Distance Matrix |

The three application CSVs were checked cell-by-cell against the matching tabs in `SupportiveDocx/Competitor Beta Dataset.xlsx`; headers and every data cell match. The source has 1,800 delivery orders, 52 vehicles, and a 12×12 distance matrix. The original workbook is retained as the source reference.

## KPI formulas

- **Baseline distance:** SUM of `Existing_Planned_Distance_Km`.
- **Allocated-order baseline distance:** SUM of `Existing_Planned_Distance_Km` only for orders actually allocated.
- **Optimized distance:** SUM of reconstructed routes for allocated orders.
- **Comparable distance improvement:** `(Allocated-order baseline - Optimized allocated-order distance) / Allocated-order baseline × 100`.
- **Average delay:** AVERAGE of `Delay_Min`.
- **On-time rate:** Count of `On Time` / total order count.
- **Vehicle utilization:** allocated weight / sum capacity of Available vehicles.
- **Allocation rate:** allocated orders / total orders.
- **Baseline/optimized cost:** For allocated orders, existing planned distance / reconstructed route distance × assigned vehicle `Cost_per_Km_INR`.
- **Estimated optimized delay:** allocated-order average delay × `(1 - comparable distance improvement / 100)`. This is a proxy, not observed performance.
- **Estimated optimized on-time rate:** allocated-order baseline on-time rate + 0.25 percentage points per 1 percentage point of comparable distance improvement, capped at 100%. This is a heuristic, not observed performance.

## Beta reconciliation

| Metric | Value |
|---|---:|
| Delivery orders | 1,800 |
| Missing IDs | 0 |
| Duplicate IDs | 0 |
| Baseline distance | 77,598.98 km |
| Average delay | 8.76 min |
| On-time orders | 1,222 |
| On-time rate | 67.89% |
| Vehicles | 52 |
| Available | 47 |
| Maintenance | 5 |
| Source-to-CSV comparison | All headers and data cells match |

## Execution result

| KPI | Baseline | Optimized | Improvement / Trade-off |
|---|---:|---:|---|
| All-order baseline distance | 77,598.98 km | — | Full source dataset |
| Allocated-order baseline distance | 6,503.17 km | 4,396.98 km optimized allocated route | 32.39% lower on the same 154 orders |
| Cost | ₹67,566.10 | ₹47,328.67 | 29.95% lower |
| Average delay | 9.19 min allocated-order baseline | 6.22 min estimated | proxy only |
| On-time rate | 67.53% allocated-order baseline | 75.63% estimated | proxy only |
| Allocation | 154/1,800 | 8.56% | remaining 1,646 flagged |
| Vehicle utilization | — | 93.69% | across available fleet capacity |

The full-order baseline distance is reported separately and is not used to calculate the allocated-order distance improvement. The route and cost comparisons use only the 154 allocated orders. The simplified constraints flag the remaining 1,646 orders; the system does not claim that every order can be delivered.

## Architecture and assumptions

- High-priority orders are polled before Medium and Low.
- Allocation prefers the order origin hub and then lowest remaining capacity.
- Each assigned vehicle uses nearest-neighbour sequencing from its hub.
- Maintenance vehicles are excluded.
- Capacity is total package weight per vehicle.
- `Cost_per_Km_INR` is applied to route distance.
- The heuristic is greedy and is not a globally optimal VRP solution.
- Delivery windows, service times, estimated time, `Distance_Km`, and `Max_Working_Minutes` are loaded (where applicable) but not enforced in route feasibility.
- The 12×12 matrix includes four hubs and eight zones; source entries are symmetric.

## Tests

Twenty JUnit tests cover allocation constraints and priority, maintenance, cumulative capacity, duplicate and malformed inputs, missing routes/matrix origins, empty files, and route distance. One Beta integration test checks the full dataset and matched-scope KPI formulas. Latest Maven result: `Tests run: 21, Failures: 0, Errors: 0, Skipped: 0`. See `tests/README.md` and `docs/TEST_REPORT.md`.

The current Beta API smoke check also returned HTTP 200 with 1,800 orders, 154 allocated, 1,646 flagged, and the same distance/KPI values shown above. Its summarized response is in `run-results/api-smoke-test-result.json`.

## Repository structure

```text
src/main/java/com/logismart/       modular Java application
  constants/                        application configuration and dataset names
  util/                             shared CSV parsing and validation utilities
src/main/resources/web/dist/       built standalone React application served by Java
web/                                React/Vite source project
tests/                            JUnit and regression tests
data/                             CSV exports and synthetic sample
docs/                             Mermaid diagrams and reports
run-results/                       execution evidence
pom.xml                           Maven build
Dockerfile / docker-compose.yml   container deployment
```
