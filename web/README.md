# React web interface

This folder contains the standalone React 18/Vite UI. It follows the supplied dashboard references with a dark navigation shell, fleet rail, KPI cards, an interactive Leaflet/OpenStreetMap map with an illustrative route preview, order screen, vehicle screen, and route table.

## Build and run

Requires Node.js 18 or later.

```powershell
npm ci
npm run build
```

`npm run build` writes production assets to `src/main/resources/web/dist`, which Maven packages and the Java server serves at `/`.

For frontend development, start the Java API on port 8080, then run:

```powershell
npm run dev
```

Open the Vite URL shown in the terminal. Requests to `/api` are proxied to the Java API.

The order and vehicle forms are explicitly read-only prototypes because the current Java API does not expose create/update endpoints.
