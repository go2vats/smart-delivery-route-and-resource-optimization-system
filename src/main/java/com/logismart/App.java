package com.logismart;

import com.logismart.constants.AppConstants;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public class App {
    private static final Path DATA = Path.of(System.getProperty("data.dir", AppConstants.DEFAULT_DATA_DIRECTORY));

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equalsIgnoreCase("run")) {
            DeliveryOptimizer.Result result = new DeliveryOptimizer().run(DATA);
            System.out.println("Source dataset: " +
                (Files.exists(DATA.resolve(AppConstants.BETA_ORDERS_FILE)) ? "Competitor Beta" : "Synthetic sample"));
            printSummary(result);
            return;
        }
        int port = Integer.parseInt(System.getProperty("port",
            Integer.toString(AppConstants.DEFAULT_HTTP_PORT)));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", App::serveWeb);
        server.createContext("/api/optimize", App::serveOptimization);
        server.start();
        System.out.println("Smart Delivery prototype running at http://localhost:" + port);
        System.out.println("Data directory: " + DATA.toAbsolutePath());
    }

    private static void serveWeb(HttpExchange exchange) throws IOException {
        String requestPath = exchange.getRequestURI().getPath();
        String resource = requestPath.equals("/") ? "index.html" : requestPath.substring(1);
        if (resource.contains("..") || resource.contains("\\") || resource.startsWith("/")) {
            sendText(exchange, 400, "Invalid web resource path", "text/plain; charset=utf-8");
            return;
        }
        String classpath = "/web/dist/" + resource;
        byte[] body;
        try (var stream = App.class.getResourceAsStream(classpath)) {
            if (stream != null) {
                body = stream.readAllBytes();
            } else {
                Path sourceResource = Path.of("src", "main", "resources", "web", "dist").resolve(resource).normalize();
                Path resourceRoot = Path.of("src", "main", "resources", "web", "dist").normalize();
                if (!sourceResource.startsWith(resourceRoot) || !Files.isRegularFile(sourceResource)) {
                    sendText(exchange, 404, "Web resource not found. Build the React UI with npm run build.",
                        "text/plain; charset=utf-8");
                    return;
                }
                body = Files.readAllBytes(sourceResource);
            }
        }
        exchange.getResponseHeaders().set("Content-Type", contentType(resource));
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream output = exchange.getResponseBody()) { output.write(body); }
    }

    private static void serveOptimization(HttpExchange exchange) throws IOException {
        try {
            DeliveryOptimizer.Result result = new DeliveryOptimizer().run(DATA);
            sendText(exchange, 200, toJson(result), "application/json; charset=utf-8");
        } catch (Exception error) {
            sendText(exchange, 500, "{\"error\":\"" + escape(error.getMessage()) + "\"}",
                "application/json; charset=utf-8");
        }
    }

    private static void sendText(HttpExchange exchange, int status, String value, String contentType)
            throws IOException {
        byte[] body = value.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream output = exchange.getResponseBody()) { output.write(body); }
    }

    private static String contentType(String resource) {
        if (resource.endsWith(".html")) return "text/html; charset=utf-8";
        if (resource.endsWith(".js")) return "text/javascript; charset=utf-8";
        if (resource.endsWith(".css")) return "text/css; charset=utf-8";
        if (resource.endsWith(".svg")) return "image/svg+xml";
        if (resource.endsWith(".json")) return "application/json; charset=utf-8";
        return "application/octet-stream";
    }

    private static void printSummary(DeliveryOptimizer.Result result) {
        System.out.printf(Locale.US,
            "Orders=%d, allocated=%d, allocation=%.2f%%, available vehicles=%d%n",
            result.orders(), result.allocated(), result.allocationRate(), result.vehiclesAvailable());
        System.out.printf(Locale.US,
            "Distance: baseline all orders=%.2f km, baseline allocated=%.2f km, optimized allocated=%.2f km, allocated-order improvement=%.2f%%%n",
            result.baselineKm(), result.allocatedBaselineKm(), result.optimizedKm(),
            result.reductionPercent());
        System.out.printf(Locale.US, "Cost: baseline=₹%.2f, optimized=₹%.2f%n",
            result.baselineCostInr(), result.optimizedCostInr());
        System.out.printf(Locale.US,
            "Delay: all-order baseline=%.2f min, allocated-order baseline=%.2f min, optimized estimate=%.2f min%n",
            result.averageDelayMin(), result.allocatedAverageDelayMin(), result.optimizedDelayMin());
        System.out.printf(Locale.US,
            "On-time: all-order baseline=%.2f%%, allocated-order baseline=%.2f%%, optimized estimate=%.2f%%, utilization=%.2f%%%n",
            result.onTimeRate(), result.allocatedOnTimeRate(),
            result.optimizedOnTimeRate(), result.utilization());
        for (var flagged : result.flagged()) {
            System.out.println("FLAGGED " + flagged.orderId() + ": " + flagged.reason());
        }
    }

    private static String toJson(DeliveryOptimizer.Result result) {
        StringBuilder json = new StringBuilder("{");
        json.append("\"orders\":").append(result.orders())
            .append(",\"allocated\":").append(result.allocated())
            .append(",\"totalVehicles\":").append(result.totalVehicles())
            .append(",\"availableVehicles\":").append(result.vehiclesAvailable())
            .append(",\"allocationRate\":").append(fmt(result.allocationRate()))
            .append(",\"baselineKm\":").append(fmt(result.baselineKm()))
            .append(",\"allocatedBaselineKm\":").append(fmt(result.allocatedBaselineKm()))
            .append(",\"optimizedKm\":").append(fmt(result.optimizedKm()))
            .append(",\"reductionPercent\":").append(fmt(result.reductionPercent()))
            .append(",\"baselineCost\":").append(fmt(result.baselineCostInr()))
            .append(",\"optimizedCost\":").append(fmt(result.optimizedCostInr()))
            .append(",\"baselineDelay\":").append(fmt(result.averageDelayMin()))
            .append(",\"allocatedBaselineDelay\":").append(fmt(result.allocatedAverageDelayMin()))
            .append(",\"optimizedDelay\":").append(fmt(result.optimizedDelayMin()))
            .append(",\"baselineOnTimeRate\":").append(fmt(result.onTimeRate()))
            .append(",\"allocatedBaselineOnTimeRate\":").append(fmt(result.allocatedOnTimeRate()))
            .append(",\"optimizedOnTimeRate\":").append(fmt(result.optimizedOnTimeRate()))
            .append(",\"utilization\":").append(fmt(result.utilization()))
            .append(",\"plans\":[");
        for (int i = 0; i < result.plans().size(); i++) {
            if (i > 0) json.append(',');
            var plan = result.plans().get(i);
            json.append("{\"vehicle\":\"").append(escape(plan.vehicleId()))
                .append("\",\"load\":").append(fmt(plan.load()))
                .append(",\"capacity\":").append(fmt(plan.capacity()))
                .append(",\"baselineKm\":").append(fmt(plan.baselineKm()))
                .append(",\"optimizedKm\":").append(fmt(plan.optimizedKm()))
                .append(",\"optimizedRoute\":\"").append(escape(String.join(" -> ", plan.optimizedRoute())))
                .append("\",\"cost\":").append(fmt(plan.costInr())).append('}');
        }
        json.append("],\"flagged\":[");
        for (int i = 0; i < result.flagged().size(); i++) {
            if (i > 0) json.append(',');
            var flagged = result.flagged().get(i);
            json.append("{\"orderId\":\"").append(escape(flagged.orderId()))
                .append("\",\"reason\":\"").append(escape(flagged.reason())).append("\"}");
        }
        json.append("],\"warnings\":[");
        for (int i = 0; i < result.warnings().size(); i++) {
            if (i > 0) json.append(',');
            json.append('"').append(escape(result.warnings().get(i))).append('"');
        }
        return json.append("]}").toString();
    }

    private static String fmt(double value) { return String.format(Locale.US, "%.2f", value); }

    private static String escape(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"")
            .replace("\n", " ").replace("\r", " ");
    }
}
