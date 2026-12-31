package com.logismart.service;

import com.logismart.model.AllocationResult;
import com.logismart.model.Order;
import com.logismart.model.UnallocatedOrder;
import com.logismart.model.Vehicle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

public class AllocationService {
    public AllocationResult allocate(List<Order> orders, List<Vehicle> vehicles,
                                     Map<String, Map<String, Double>> distances) {
        Map<String, List<Order>> assignments = new LinkedHashMap<>();
        Map<String, Double> loads = new LinkedHashMap<>();
        for (Vehicle v : vehicles) {
            assignments.put(v.id(), new ArrayList<>());
            loads.put(v.id(), 0.0);
        }
        PriorityQueue<Order> queue = new PriorityQueue<>(
            Comparator.comparingInt((Order o) -> priority(o.priority())).thenComparing(Order::id));
        queue.addAll(orders);
        List<UnallocatedOrder> unallocated = new ArrayList<>();
        while (!queue.isEmpty()) {
            Order o = queue.poll();
            Vehicle chosen = null;
            double bestRemaining = Double.MAX_VALUE;
            for (Vehicle v : vehicles) {
                if (!v.available()) continue;
                if (!v.type().equalsIgnoreCase(o.vehicleType())) continue;
                if (o.weightKg() > v.capacityKg()) continue;
                if (loads.get(v.id()) + o.weightKg() > v.capacityKg()) continue;
                if (!hasDistance(distances, o.originHub(), o.zone())) continue;
                double remaining = v.capacityKg() - loads.get(v.id()) - o.weightKg();
                boolean sameHub = v.hub().equalsIgnoreCase(o.originHub());
                if (chosen == null || (sameHub && !chosen.hub().equalsIgnoreCase(o.originHub()))
                    || (sameHub == chosen.hub().equalsIgnoreCase(o.originHub()) && remaining < bestRemaining)) {
                    chosen = v;
                    bestRemaining = remaining;
                }
            }
            if (chosen == null) {
                unallocated.add(new UnallocatedOrder(o.id(), reason(o, vehicles, distances)));
            } else {
                assignments.get(chosen.id()).add(o);
                loads.put(chosen.id(), loads.get(chosen.id()) + o.weightKg());
            }
        }
        return new AllocationResult(unallocated, assignments);
    }

    private static int priority(String p) {
        return switch (p == null ? "" : p.toLowerCase()) {
            case "high" -> 0;
            case "medium" -> 1;
            default -> 2;
        };
    }

    private static String reason(Order o, List<Vehicle> vehicles,
                                 Map<String, Map<String, Double>> distances) {
        boolean incompatible = true;
        boolean availableMatching = false;
        for (Vehicle v : vehicles) {
            if (v.type().equalsIgnoreCase(o.vehicleType())) incompatible = false;
            if (v.available() && v.type().equalsIgnoreCase(o.vehicleType())) availableMatching = true;
        }
        if (!hasDistance(distances, o.originHub(), o.zone())) return "No Feasible Route";
        if (incompatible) return "Incompatible Vehicle Type";
        if (!availableMatching) return "No Available Vehicle";
        if (vehicles.stream().filter(v -> v.available() && v.type().equalsIgnoreCase(o.vehicleType()))
                .allMatch(v -> o.weightKg() > v.capacityKg())) return "Exceeds Capacity";
        return "Insufficient Capacity";
    }

    private static boolean hasDistance(Map<String, Map<String, Double>> distances,
                                       String from, String to) {
        return distances.containsKey(from) && distances.get(from).containsKey(to);
    }
}
