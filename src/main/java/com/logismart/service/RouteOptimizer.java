package com.logismart.service;

import com.logismart.model.Order;
import com.logismart.model.Vehicle;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class RouteOptimizer {
    public record VehicleRoute(String vehicleId, List<String> zones, double loadKg,
                               double capacityKg, double baselineKm, double optimizedKm,
                               List<String> optimizedRoute, double costInr) {}

    public List<VehicleRoute> optimize(List<Vehicle> vehicles, Map<String, List<Order>> assignments,
                                       Map<String, Map<String, Double>> distances) {
        List<VehicleRoute> routes = new ArrayList<>();
        for (Vehicle v : vehicles) {
            List<Order> group = assignments.getOrDefault(v.id(), List.of());
            List<String> zones = group.stream().map(Order::zone).toList();
            List<String> remaining = new ArrayList<>(zones);
            List<String> sequence = new ArrayList<>();
            String current = v.hub();
            while (!remaining.isEmpty()) {
                String next = null;
                double best = Double.POSITIVE_INFINITY;
                for (String zone : remaining) {
                    double d = distance(distances, current, zone);
                    if (d < best) { best = d; next = zone; }
                }
                sequence.add(next);
                remaining.remove(next);
                current = next;
            }
            double optimized = routeDistance(distances, v.hub(), sequence);
            double baseline = group.stream().mapToDouble(Order::baselineDistanceKm).sum();
            if (baseline == 0) {
                String start = v.hub();
                baseline = 0;
                for (String zone : zones) {
                    baseline += distance(distances, start, zone);
                    start = zone;
                }
                if (!zones.isEmpty()) baseline += distance(distances, start, v.hub());
            }
            double load = group.stream().mapToDouble(Order::weightKg).sum();
            routes.add(new VehicleRoute(v.id(), zones, load, v.capacityKg(), baseline, optimized,
                sequence, optimized * v.costPerKm()));
        }
        return routes;
    }

    public double distance(Map<String, Map<String, Double>> distances, String from, String to) {
        Double d = distances.getOrDefault(from, Map.of()).get(to);
        if (d == null) return Double.POSITIVE_INFINITY;
        return d;
    }

    public double routeDistance(Map<String, Map<String, Double>> distances, String hub,
                               List<String> sequence) {
        if (sequence.isEmpty()) return 0;
        double total = 0;
        String current = hub;
        for (String zone : sequence) {
            total += distance(distances, current, zone);
            current = zone;
        }
        total += distance(distances, current, hub);
        return total;
    }
}
