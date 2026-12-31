# Schema and workbook reconciliation

## Supplied data

- Competitor Alpha was not in the workspace bundle and was not fabricated.
- Competitor Beta is the primary dataset.
- 1,800 Delivery Orders, 52 vehicles (47 available, 5 maintenance), and a 12×12 zone matrix were reconciled.
- The three Beta tabs were converted to application-readable CSV copies in `data/`.

## Field reconciliation

| Workbook field | Java representation | Reconciliation |
|---|---|---|
| Order_ID | `Order.id` | 0 missing, 0 duplicates |
| Origin_Hub | `Order.originHub` | mapped directly |
| Destination_Zone | `Order.zone` | all 12 matrix labels reconciled |
| Distance_Km | — | present in source but not used by current route/KPI model |
| Package_Weight_Kg | `Order.weightKg` | positive numeric input expected |
| Priority | `Order.priority` | High/Medium/Low |
| Delivery_Window | — | loaded in source; not modeled as a constraint |
| Required_Vehicle_Type | `Order.vehicleType` | Bike/Van/Mini Truck |
| Service_Time_Min | — | present in source; not used in route-duration constraints |
| Existing_Planned_Distance_Km | `Order.baselineDistanceKm` | SUM = 77,598.98 km |
| Existing_Estimated_Time_Min | — | present in source; not used by current calculations |
| Delay_Min | `Order.delayMin` | AVERAGE = 8.76 min |
| Delivery_Status | `Order.deliveryStatus` | 1,222/487/91 counts |
| Vehicle_ID | `Vehicle.id` | 52 unique |
| Hub/Vehicle_Type/Capacity_Kg | `Vehicle.*` | mapped directly |
| Cost_per_Km_INR | `Vehicle.costPerKm` | mapped directly |
| Availability | `Vehicle.available` | 47 true/5 false |
| Max_Working_Minutes | `Vehicle.maxWorkingMinutes` | mapped but not enforced as a route-time constraint |

## Schema mismatches

- The synthetic sample uses `Load_Units`/`Capacity_Units`, while the Beta/data dictionary use kilograms. The loader has a separate sample mode.
- `Existing_Estimated_Time_Min`, `Delivery_Window`, `Service_Time_Min`, `Distance_Km` and vehicle working minutes exist in Beta but are not used by the simplified capacity/routing model.
- Optimized distance is reconstructed by the application; there is no source workbook optimized route to validate against.
- Distance improvement compares allocated-order baseline distance with the optimized routes for those same allocated orders. Full-order baseline distance is kept separate.
- Optimized delay and on-time figures are estimates derived from the allocated-order baseline and distance improvement, not observed values.
- The Data Analysis Template has been populated across all six original tabs and a `Data & Formula Coverage` tab. Workbook test entries include the 21 JUnit tests and clearly distinguish the API/synthetic evidence and SelfTest helper.

## Duplicates and missing values

- 1,800 rows; no missing `Order_ID`; no duplicate `Order_ID`.
- 52 vehicle rows; no duplicate vehicles observed.
- 47 Available / 5 Maintenance.
- Status breakdown: 1,222 On Time, 487 At Risk, 91 Delayed.
- The CSV exports were compared cell-by-cell against the three corresponding sheets in the source workbook; no header or cell differences were found.
