# src/main module

The Java module is organized as:
- `com.logismart.constants`: shared application configuration and dataset filenames
- `com.logismart.util`: reusable CSV parsing and validation utilities
- `com.logismart.model`: immutable domain DTO records
- `com.logismart.service.DataLoader`: CSV ingestion of the source workbook exports
- `com.logismart.service.Validator`: duplicate, missing, capacity and matrix checks
- `com.logismart.service.AllocationService`: priority queue and greedy hub/capacity-aware allocation
- `com.logismart.service.RouteOptimizer`: nearest-neighbour route and route cost
- `com.logismart.service.KpiService`: baseline/optimized KPI formulas
- `com.logismart.DeliveryOptimizer`: application façade
- `com.logismart.App`: dependency-free HTTP API and dashboard

The dashboard source is the React/Vite project in `web/`. Build it with `npm ci; npm run build` from that directory. Vite writes production assets to `src/main/resources/web/dist`, which `App` serves at `/` and `/assets/*`.
