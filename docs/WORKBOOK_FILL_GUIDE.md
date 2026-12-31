# Workbook fill guide

Do not modify the final `.docx` file. Copy the exact values below into a working copy/export only.

## Project identity

| Field | Value |
|---|---|
| Project title | Smart Delivery Route and Resource Optimization System |
| Project ID | MSDS-MINOR-OPT-001 |
| Client | LogiSmart India |
| Student | Niraj Kumar |
| Enrolment number | O25MSD110251 |
| Program / Batch | M.Sc (Data Science)-V2 |

## Competitor and data note

Write: “Competitor Alpha was not supplied in the workspace bundle. Competitor Beta was used as the primary operational dataset.”

## Baseline KPI table

| KPI | Value |
|---|---:|
| Total orders | 1,800 |
| Baseline total planned distance | 77,598.98 km |
| Average delay | 8.76 min |
| On-time delivery rate | 67.89% |
| On-time / At Risk / Delayed | 1,222 / 487 / 91 |
| Fleet vehicles | 52 |
| Available vehicles | 47 |
| Maintenance vehicles | 5 |
| Source CSV reconciliation | All CSV headers and cells match source workbook |

## Optimized run table

| KPI | Baseline | Optimized | Result |
|---|---:|---:|---|
| Full-order baseline distance | 77,598.98 km | — | All 1,800 source orders |
| Allocated-order distance | 6,503.17 km baseline | 4,396.98 km optimized | 32.39% lower on same 154 orders |
| Estimated cost | ₹67,566.10 | ₹47,328.67 | 29.95% lower |
| Average delay | 9.19 min allocated baseline | 6.22 min estimated | proxy |
| On-time rate | 67.53% allocated baseline | 75.63% estimated | proxy |
| Allocation | — | 154/1,800 | 8.56% |
| Vehicle utilization | — | 93.69% | available-fleet capacity |

The full-order baseline total is separate. The 32.39% distance result compares existing planned distance and matrix-based nearest-neighbour routes for the same 154 allocated orders. It is not a tested real-world fleet simulation.

## Test evidence

| Test | Result |
|---|---|
| TC-01 valid allocation | Pass |
| TC-02 maintenance with available alternative | Pass |
| TC-02b maintenance only | Pass |
| TC-03 overweight | Pass |
| TC-03b incompatible vehicle | Pass |
| TC-04 negative/missing fields | Pass |
| TC-04b nonnumeric distance | Pass |
| TC-04c malformed matrix row | Pass |
| TC-05 duplicate ID | Pass |
| TC-06 no feasible route | Pass |
| TC-07 five-order manual subset | Pass |
| TC-08 cumulative insufficient capacity | Pass |
| TC-09 duplicate vehicle ID | Pass |
| TC-10 missing matrix origin | Pass |
| TC-11 empty orders | Pass |
| TC-12 duplicate matrix origin | Pass |
| TC-13 empty distance matrix | Pass |
| TC-14 missing vehicle header | Pass |
| TC-15 priority ordering | Pass |
| TC-16 same-hub preference | Pass |
| IT-01 full Beta integration run | Pass |
| Maven suite | 21 tests, 0 failures, 0 errors |

## Limitations and trade-offs

- Nearest-neighbour does not guarantee a global optimum.
- 1,646 of 1,800 orders are flagged under the simplified hard capacity/type allocation.
- No real delivery-time, traffic or time-window model was provided.
- Optimized delay and on-time values are transparent proxy estimates.
- The CSV files are cell-by-cell reconciled with `SupportiveDocx/Competitor Beta Dataset.xlsx`.
- The service is stateless and container-ready but not connected to a production database or cloud service.
