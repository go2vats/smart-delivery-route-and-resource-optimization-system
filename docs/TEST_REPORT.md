# Test report

**Test environment:** Java 17, Windows, Maven 3.9.9.

**Test date:** 2026-12-31.
**Latest Maven result:** `Tests run: 21, Failures: 0, Errors: 0, Skipped: 0`.
**HTTP smoke check:** `GET /api/optimize` returned HTTP 200 against Competitor Beta; the summary is in `run-results/api-smoke-test-result.json`.

## JUnit coverage

| Test | Coverage | Result |
|---|---|---|
| TC-01 | Valid compatible vehicle assignment | PASS |
| TC-02 | Maintenance vehicle skipped when an available match exists | PASS |
| TC-02b | Maintenance-only match returns `No Available Vehicle` | PASS |
| TC-03 | Order heavier than every matching vehicle returns `Exceeds Capacity` | PASS |
| TC-03b | No matching vehicle type returns `Incompatible Vehicle Type` | PASS |
| TC-04 | Missing IDs, negative package weight, and non-positive capacity are reported | PASS |
| TC-04b | Nonnumeric distance reports field and row | PASS |
| TC-04c | Ragged matrix row reports malformed row | PASS |
| TC-05 | Duplicate order ID is detected | PASS |
| TC-06 | Missing origin-to-destination edge returns `No Feasible Route` | PASS |
| TC-07 | Five-order, two-vehicle hand-calculated route totals 26 km | PASS |
| TC-08 | Remaining capacity too small returns `Insufficient Capacity` | PASS |
| TC-09 | Duplicate vehicle ID is detected | PASS |
| TC-10 | Blank matrix origin is rejected | PASS |
| TC-11 | Header-only order CSV is rejected as empty | PASS |
| TC-12 | Duplicate matrix origin is rejected | PASS |
| TC-13 | Header-only distance matrix is rejected as empty | PASS |
| TC-14 | Missing required vehicle header is rejected | PASS |
| TC-15 | High-priority order is allocated before Low-priority order | PASS |
| TC-16 | Same-hub vehicle is preferred for equal-capacity candidates | PASS |
| IT-01 | Full Competitor Beta data and KPI integration | PASS |

## Data verification

The three `data/Competitor_Beta_*.csv` files were compared cell-by-cell with the matching sheets in `SupportiveDocx/Competitor Beta Dataset.xlsx`. Headers and every cell matched: 1,800 delivery orders, 52 vehicles, and 12 matrix rows with 12 distance columns. Recalculated source values are 77,598.98 km all-order baseline distance, 8.76 minutes average delay, 1,222 On Time / 487 At Risk / 91 Delayed, and 47 Available / 5 Maintenance vehicles.

## Current Beta result

| Metric | Value | Scope / meaning |
|---|---:|---|
| Orders | 1,800 | Full input |
| Allocated | 154 (8.56%) | 1,646 flagged |
| Full-order baseline distance | 77,598.98 km | SUM of source `Existing_Planned_Distance_Km` |
| Allocated-order baseline distance | 6,503.17 km | Existing planned distance for the 154 allocated orders |
| Optimized distance | 4,396.98 km | Reconstructed routes for the same 154 allocated orders |
| Comparable distance improvement | 32.39% | Allocated-order baseline versus allocated-order route distance |
| Allocated-order cost | INR 67,566.10 baseline; INR 47,328.67 optimized | 29.95% lower; cost applies assigned-vehicle rate |
| Delay | 9.19 min allocated baseline; 6.22 min estimated | Estimate is an unvalidated proxy |
| On-time | 67.53% allocated baseline; 75.63% estimated | Estimate is an unvalidated proxy |
| Vehicle utilization | 93.69% | Allocated load / available fleet capacity |

The full-order baseline is not compared directly with optimized distance: the route model allocates only 154 orders, so a full-input baseline versus partial-output optimized comparison would overstate improvement. Route sequencing is a nearest-neighbour heuristic, not a global optimum.

## Additional scope limits

`Delivery_Window`, `Service_Time_Min`, `Existing_Estimated_Time_Min`, `Distance_Km`, and `Max_Working_Minutes` are not constraints in the current routing model. No live traffic, cloud deployment, load/concurrency, authentication, persistence, or production performance test is claimed. `SelfTest.java` is a separate assertion-based regression helper, not included in the Maven test count. The HTTP API smoke check is separate from the JUnit integration test.
