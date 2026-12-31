package com.logismart.service;

import com.logismart.model.Order;

import java.util.List;

public class KpiService {
    public record Kpis(int totalOrders, int allocatedOrders, double allocationRate,
                       double baselineDistanceKm, double allocatedBaselineDistanceKm,
                       double optimizedDistanceKm, double distanceImprovement,
                       double baselineCostInr, double optimizedCostInr, double averageDelayMin,
                       double allocatedAverageDelayMin, double optimizedDelayMin, double onTimeRate,
                       double allocatedOnTimeRate, double optimizedOnTimeRate,
                       double vehicleUtilization) {}

    public Kpis calculate(List<Order> orders, List<Order> allocatedOrders, double baselineDistance,
                          double allocatedBaselineDistance, double optimizedDistance,
                          double baselineCost, double optimizedCost, double allocatedLoad,
                          double availableCapacity) {
        double improvement = allocatedBaselineDistance == 0 ? 0 :
            (allocatedBaselineDistance - optimizedDistance) * 100 / allocatedBaselineDistance;
        double avgDelay = orders.stream().mapToDouble(Order::delayMin).average().orElse(0);
        double allocatedAvgDelay = allocatedOrders.stream().mapToDouble(Order::delayMin).average().orElse(0);
        long onTime = orders.stream().filter(o -> "On Time".equalsIgnoreCase(o.deliveryStatus())).count();
        long allocatedOnTime = allocatedOrders.stream()
            .filter(o -> "On Time".equalsIgnoreCase(o.deliveryStatus())).count();
        double onTimeRate = orders.isEmpty() ? 0 : onTime * 100.0 / orders.size();
        double allocatedOnTimeRate = allocatedOrders.isEmpty() ? 0 :
            allocatedOnTime * 100.0 / allocatedOrders.size();
        double allocationRate = orders.isEmpty() ? 0 : allocatedOrders.size() * 100.0 / orders.size();
        double utilization = availableCapacity == 0 ? 0 : allocatedLoad * 100 / availableCapacity;
        double optimizedDelay = allocatedAvgDelay * (1 - improvement / 100);
        double optimizedOnTime = Math.min(100,
            allocatedOnTimeRate + Math.max(0, improvement * 0.25));
        return new Kpis(orders.size(), allocatedOrders.size(), allocationRate, baselineDistance,
            allocatedBaselineDistance, optimizedDistance, improvement, baselineCost,
            optimizedCost, avgDelay, allocatedAvgDelay, optimizedDelay, onTimeRate,
            allocatedOnTimeRate, optimizedOnTime, utilization);
    }
}
