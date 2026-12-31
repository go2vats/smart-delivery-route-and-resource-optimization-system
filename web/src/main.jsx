import React, { useEffect, useRef, useState } from "react";
import { createRoot } from "react-dom/client";
import L from "leaflet";
import "leaflet/dist/leaflet.css";
import "./style.css";

const PROJECT_NAME = "Smart Delivery Route and Resource Optimization System";
const PROJECT_SLUG = "smart-delivery-route-and-resource-optimization-system";
const GITHUB_URL = "https://github.com/go2vats/smart-delivery-route-and-resource-optimization-system";
const MUMBAI_CENTER = [19.076, 72.8777];
const DEMO_ROUTE = [
  { name: "Hub", position: [19.1175, 72.906] },
  { name: "Stop 1", position: [19.1105, 72.912] },
  { name: "Stop 2", position: [19.102, 72.916] },
  { name: "Stop 3", position: [19.094, 72.912] },
  { name: "Stop 4", position: [19.087, 72.906] }
];
const CONTACT_LINKS = [
  ["Website", "https://go2vats.github.io/"],
  ["LinkedIn", "https://www.linkedin.com/in/go2vats"],
  ["Twitter", "https://twitter.com/go2vats"],
  ["GitHub", "https://github.com/go2vats"]
];

function TruckIcon({ className = "" }) {
  return <svg className={className} viewBox="0 0 32 32" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden="true">
    <path d="M3 20h18V9H11l-4 5H3z" /><path d="M21 13h5l3 4v3h-8" />
    <circle cx="9" cy="21" r="3" /><circle cx="24" cy="21" r="3" />
  </svg>;
}

function Metric({ label, value, note }) {
  return <article className="metric"><label>{label}</label><strong>{value}</strong>{note && <small>{note}</small>}</article>;
}

function RouteMap() {
  const mapElement = useRef(null);

  useEffect(() => {
    if (!mapElement.current) return undefined;

    const map = L.map(mapElement.current).setView(MUMBAI_CENTER, 11);
    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
      maxZoom: 19
    }).addTo(map);

    const route = L.polyline(DEMO_ROUTE.map(stop => stop.position), {
      color: "#e33139",
      weight: 5,
      opacity: 0.95
    }).addTo(map);
    map.fitBounds(route.getBounds(), { padding: [55, 55] });

    DEMO_ROUTE.forEach((stop, index) => {
      const isHub = index === 0;
      const icon = L.divIcon({
        className: isHub ? "route-stop-icon route-hub-icon" : "route-stop-icon",
        html: `<span>${isHub ? "H" : index}</span>`,
        iconSize: isHub ? [38, 38] : [32, 32],
        iconAnchor: isHub ? [19, 19] : [16, 16]
      });
      L.marker(stop.position, { icon, title: stop.name })
        .addTo(map)
        .bindTooltip(stop.name, {
          permanent: true,
          direction: index === DEMO_ROUTE.length - 1 ? "bottom" : "top",
          offset: [0, isHub ? -16 : -13],
          className: "route-tooltip"
        });

      const nextStop = DEMO_ROUTE[index + 1];
      if (!nextStop) return;

      const start = map.latLngToLayerPoint(stop.position);
      const end = map.latLngToLayerPoint(nextStop.position);
      const angle = Math.atan2(end.y - start.y, end.x - start.x) * 180 / Math.PI;
      const midpoint = [
        (stop.position[0] + nextStop.position[0]) / 2,
        (stop.position[1] + nextStop.position[1]) / 2
      ];
      L.marker(midpoint, {
        interactive: false,
        icon: L.divIcon({
          className: "route-direction-icon",
          html: `<span style="transform: rotate(${angle}deg)">➤</span>`,
          iconSize: [20, 20],
          iconAnchor: [10, 10]
        })
      }).addTo(map);
    });

    return () => map.remove();
  }, []);

  return <section className="map-frame" aria-label="OpenStreetMap city overview">
    <div className="map-heading"><strong>OpenStreetMap · Mumbai route preview</strong>
      <a href="https://www.openstreetmap.org/#map=13/19.102/72.911" target="_blank" rel="noreferrer">View larger map</a>
    </div>
    <div className="map-canvas" ref={mapElement} role="region" aria-label="Interactive Mumbai map with an illustrative route, hub, numbered stops, and direction arrows" />
    <p className="map-note">The red route is illustrative only. The CSV contains hub/zone names and distances but no latitude/longitude coordinates, so this is not an actual optimized delivery route.</p>
  </section>;
}

function Dashboard({ data }) {
  const totalVehicles = data.totalVehicles ?? data.availableVehicles;
  const cards = [
    ["Total Orders", data.orders],
    ["Pending Orders", data.orders - data.allocated],
    ["Total Vehicles", totalVehicles],
    ["Active Vehicles", data.availableVehicles],
    ["Route Distance", `${data.optimizedKm} km`],
    ["Cost Efficiency", `₹${data.optimizedCost}`]
  ];
  return <div className="dashboard-page">
    <div className="metric-grid">{cards.map(([label, value]) => <Metric key={label} label={label} value={value} />)}</div>
    <RouteMap />
    <section className="panel kpi-strip">
      <div><span>Baseline distance · all orders</span><strong>{data.baselineKm} km</strong></div>
      <div><span>Baseline distance · allocated orders</span><strong>{data.allocatedBaselineKm} km</strong></div>
      <div><span>Optimized distance · allocated orders</span><strong>{data.optimizedKm} km</strong></div>
      <div><span>Allocated-order distance improvement</span><strong>{data.reductionPercent}%</strong></div>
      <div><span>Allocation rate</span><strong>{data.allocationRate}%</strong></div>
      <div><span>Vehicle utilization</span><strong>{data.utilization}%</strong></div>
    </section>
  </div>;
}

function OrdersPage({ data }) {
  return <div className="content-page">
    <section className="panel order-form">
      <h2>Order Dataset</h2>
      <p className="muted">Orders are loaded from the project CSV dataset. This prototype does not provide order editing.</p>
      <div className="summary-grid">
        <Metric label="Total Orders" value={data.orders} />
        <Metric label="Allocated" value={data.allocated} />
        <Metric label="Unallocated" value={data.flagged.length} />
      </div>
    </section>
    <section className="panel">
      <h2>Flagged / Unallocated Orders <span className="count-pill">{data.flagged.length}</span></h2>
      {data.flagged.length === 0 ? <p>No unallocated orders.</p> :
        <div className="order-list">{data.flagged.slice(0, 100).map(order =>
          <article className="order-card" key={order.orderId}>
            <h3>{order.orderId}</h3><span className="status-flag">Unallocated</span><p>Reason: {order.reason}</p>
          </article>)}</div>}
      {data.flagged.length > 100 && <p className="muted">Showing the first 100 flagged orders.</p>}
    </section>
  </div>;
}

function VehiclesPage({ data, selectedVehicle, onSelectVehicle, onClearVehicle }) {
  const plans = selectedVehicle
    ? data.plans.filter(plan => plan.vehicle === selectedVehicle)
    : data.plans;
  return <div className="content-page">
    <section className="panel order-form">
      <h2>Vehicle Master · Read-only</h2>
      <p className="muted">Select a vehicle to view its route. Fleet records are loaded from the supplied dataset and are not editable in this prototype.</p>
      <div className="summary-grid">
        <Metric label="Total Vehicles" value={data.totalVehicles ?? data.availableVehicles} />
        <Metric label="Available" value={data.availableVehicles} />
        <Metric label="Vehicles with Routes" value={data.plans.length} />
      </div>
    </section>
    <section className="panel">
      <h2>Vehicle Route Comparison</h2>
      {selectedVehicle && <p className="selection-note">
        Showing {plans.length ? selectedVehicle : `no route for ${selectedVehicle}`}.
        <button className="text-button" onClick={onClearVehicle}>Show all vehicles</button>
      </p>}
      <div className="table-scroll"><table><thead><tr><th>Vehicle</th><th>Load / Capacity</th><th>Baseline</th><th>Optimized</th><th>Route</th></tr></thead>
        <tbody>{plans.map(plan => <tr key={plan.vehicle} className={selectedVehicle === plan.vehicle ? "selected-row" : ""}>
          <td><button className="table-link" onClick={() => onSelectVehicle(plan.vehicle)}>{plan.vehicle}</button></td><td>{plan.load} / {plan.capacity} kg</td>
          <td>{plan.baselineKm} km</td><td>{plan.optimizedKm} km</td><td>{plan.optimizedRoute}</td>
        </tr>)}</tbody>
      </table></div>
      {!plans.length && <p className="muted">No allocated route was returned for this vehicle.</p>}
    </section>
  </div>;
}

function AboutPage() {
  return <div className="content-page">
    <section className="panel about-panel">
      <h2>About this project</h2>
      <p className="muted">{PROJECT_NAME} (SDRROS) is a Java 17 prototype for delivery allocation, route optimization, and KPI comparison.</p>
      <dl className="profile-details">
        <div><dt>Student Name</dt><dd>Niraj Kumar</dd></div>
        <div><dt>Enrolment Number</dt><dd>O25MSD110251</dd></div>
        <div><dt>Program / Batch</dt><dd>M.Sc (Data Science)-V2</dd></div>
        <div><dt>Project</dt><dd>{PROJECT_SLUG} (SDRROS)</dd></div>
        <div><dt>GitHub Repository</dt><dd><a href={GITHUB_URL} target="_blank" rel="noreferrer">{GITHUB_URL}</a></dd></div>
      </dl>
      <h2>Contact &amp; profiles</h2>
      <ul className="contact-links">{CONTACT_LINKS.map(([label, url]) =>
        <li key={label}><strong>{label}</strong><a href={url} target="_blank" rel="noreferrer">{url}</a></li>)}</ul>
    </section>
  </div>;
}

function App() {
  const [page, setPage] = useState("dashboard");
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false);
  const [selectedVehicle, setSelectedVehicle] = useState(null);
  const [data, setData] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    fetch("/api/optimize")
      .then(response => {
        if (!response.ok) throw new Error(`Optimization API returned HTTP ${response.status}`);
        return response.json();
      })
      .then(setData)
      .catch(reason => setError(reason.message));
  }, []);

  const nav = [["dashboard", "Dashboard"], ["orders", "Orders"], ["vehicles", "Vehicles"], ["about", "About"]];
  const title = nav.find(([key]) => key === page)?.[1] ?? "Dashboard";
  return <div className={`app-shell${sidebarCollapsed ? " sidebar-collapsed" : ""}`}>
    <aside className="sidebar">
      <button className="collapse-button" aria-label={sidebarCollapsed ? "Expand sidebar" : "Collapse sidebar"}
        aria-expanded={!sidebarCollapsed} onClick={() => setSidebarCollapsed(!sidebarCollapsed)}>
        {sidebarCollapsed ? "»" : "«"}
      </button>
      <div className="brand"><TruckIcon className="brand-truck" />
        <span className="brand-copy"><strong>SDRROS</strong><small>{PROJECT_NAME}</small></span>
      </div>
      <div className="vehicle-menu">{data?.plans.slice(0, 12).map(plan =>
        <button className={`vehicle-item${selectedVehicle === plan.vehicle ? " selected" : ""}`} key={plan.vehicle}
          title={`View ${plan.vehicle} route`} onClick={() => { setSelectedVehicle(plan.vehicle); setPage("vehicles"); }}>
          <TruckIcon /><span>{plan.vehicle}</span>
        </button>)}</div>
    </aside>
    <main className="main-content">
      <header className="topbar"><div className="topbar-heading"><h1>{title}</h1><p className="project-name">{PROJECT_NAME} (SDRROS)</p></div><nav aria-label="Main navigation">
        {nav.map(([key, label]) => <button key={key} className={page === key ? "active" : ""} onClick={() => setPage(key)}>{label}</button>)}
      </nav></header>
      <div className="page-content">
        {error && <div role="alert" className="error-box">Could not load optimization results: {error}</div>}
        {!error && !data && <div className="loading">Loading optimization results…</div>}
        {data && page === "dashboard" && <Dashboard data={data} />}
        {data && page === "orders" && <OrdersPage data={data} />}
        {data && page === "vehicles" && <VehiclesPage data={data} selectedVehicle={selectedVehicle}
          onSelectVehicle={setSelectedVehicle} onClearVehicle={() => setSelectedVehicle(null)} />}
        {page === "about" && <AboutPage />}
      </div>
      <footer className="app-footer">
        <span>{PROJECT_NAME} (SDRROS)</span>
        <span>Niraj Kumar · O25MSD110251 · M.Sc (Data Science)-V2</span>
        <a href={GITHUB_URL} target="_blank" rel="noreferrer">GitHub repository</a>
      </footer>
    </main>
  </div>;
}

createRoot(document.getElementById("root")).render(<App />);
