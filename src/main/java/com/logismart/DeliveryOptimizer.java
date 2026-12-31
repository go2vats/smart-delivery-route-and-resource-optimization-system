package com.logismart;

import com.logismart.constants.AppConstants;
import com.logismart.model.AllocationResult;
import com.logismart.model.Order;
import com.logismart.model.UnallocatedOrder;
import com.logismart.model.Vehicle;
import com.logismart.service.AllocationService;
import com.logismart.service.DataLoader;
import com.logismart.service.KpiService;
import com.logismart.service.RouteOptimizer;
import com.logismart.service.Validator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class DeliveryOptimizer {
    public record VehiclePlan(String vehicleId, List<String> zones, double load, double capacity,
                              List<String> optimizedRoute, double baselineKm, double optimizedKm,
                              double costInr) {}
    public record FlaggedOrder(String orderId, String reason) {}
    public record Result(int orders, int allocated, int totalVehicles, int vehiclesAvailable,
                         double baselineKm, double allocatedBaselineKm, double optimizedKm,
                         double reductionPercent,
                         double baselineCostInr, double optimizedCostInr,
                         double averageDelayMin, double allocatedAverageDelayMin,
                         double optimizedDelayMin, double onTimeRate,
                         double allocatedOnTimeRate, double optimizedOnTimeRate,
                         double allocationRate, double utilization,
                         List<VehiclePlan> plans, List<FlaggedOrder> flagged,
                         List<String> warnings) {}

    public Result run(Path dataDir) throws IOException {
        Path betaOrders = dataDir.resolve(AppConstants.BETA_ORDERS_FILE);
        Path betaVehicles = dataDir.resolve(AppConstants.BETA_VEHICLES_FILE);
        Path betaDistances = dataDir.resolve(AppConstants.BETA_DISTANCES_FILE);
        boolean beta = Files.exists(betaOrders) && Files.exists(betaVehicles) && Files.exists(betaDistances);

        DataLoader loader = new DataLoader();
        List<Order> orders = loader.loadOrders(beta ? betaOrders :
            dataDir.resolve(AppConstants.SAMPLE_ORDERS_FILE));
        List<Vehicle> vehicles = loader.loadVehicles(beta ? betaVehicles :
            dataDir.resolve(AppConstants.SAMPLE_VEHICLES_FILE));
        Map<String, Map<String, Double>> distances = loader.loadDistances(beta ? betaDistances :
            dataDir.resolve(AppConstants.SAMPLE_DISTANCES_FILE));

        Validator validator = new Validator();
        List<String> warnings = validator.validate(orders, vehicles, distances);
        AllocationResult allocation = new AllocationService().allocate(orders, vehicles, distances);
        RouteOptimizer optimizer = new RouteOptimizer();
        List<RouteOptimizer.VehicleRoute> routes =
            optimizer.optimize(vehicles, allocation.assignments(), distances);

        double baselineKm = beta
            ? orders.stream().mapToDouble(Order::baselineDistanceKm).sum()
            : routes.stream().mapToDouble(RouteOptimizer.VehicleRoute::baselineKm).sum();
        double optimizedKm = routes.stream().mapToDouble(RouteOptimizer.VehicleRoute::optimizedKm).sum();
        double allocatedBaselineKm = routes.stream()
            .mapToDouble(RouteOptimizer.VehicleRoute::baselineKm).sum();
        double baselineCost = beta
            ? routes.stream()
                .flatMap(route -> allocation.assignments().getOrDefault(route.vehicleId(), List.of()).stream()
                    .map(order -> order.baselineDistanceKm() *
                        vehicles.stream().filter(v -> v.id().equals(route.vehicleId())).findFirst().orElseThrow().costPerKm()))
                .mapToDouble(Double::doubleValue).sum()
            : routes.stream().mapToDouble(RouteOptimizer.VehicleRoute::baselineKm).sum() * 11;
        double optimizedCost = routes.stream().mapToDouble(RouteOptimizer.VehicleRoute::costInr).sum();

        double allocatedLoad = routes.stream().mapToDouble(RouteOptimizer.VehicleRoute::loadKg).sum();
        double availableCapacity = vehicles.stream().filter(Vehicle::available)
            .mapToDouble(Vehicle::capacityKg).sum();
        int allocated = orders.size() - allocation.unallocated().size();
        List<Order> allocatedOrders = allocation.assignments().values().stream()
            .flatMap(List::stream).toList();
        KpiService.Kpis kpis = new KpiService().calculate(orders, allocatedOrders, baselineKm,
            allocatedBaselineKm, optimizedKm, baselineCost, optimizedCost, allocatedLoad,
            availableCapacity);

        List<VehiclePlan> plans = routes.stream()
            .filter(r -> r.loadKg() > 0)
            .map(r -> new VehiclePlan(r.vehicleId(), r.zones(), r.loadKg(), r.capacityKg(),
                r.optimizedRoute(), r.baselineKm(), r.optimizedKm(), r.costInr()))
            .toList();
        List<FlaggedOrder> flagged = allocation.unallocated().stream()
            .map(u -> new FlaggedOrder(u.orderId(), u.reason())).toList();
        for (FlaggedOrder f : flagged) {
            warnings.add("Order " + f.orderId() + " unallocated: " + f.reason());
        }
        int available = (int) vehicles.stream().filter(Vehicle::available).count();
        return new Result(kpis.totalOrders(), kpis.allocatedOrders(), vehicles.size(), available,
            kpis.baselineDistanceKm(), kpis.allocatedBaselineDistanceKm(),
            kpis.optimizedDistanceKm(), kpis.distanceImprovement(),
            kpis.baselineCostInr(), kpis.optimizedCostInr(), kpis.averageDelayMin(),
            kpis.allocatedAverageDelayMin(), kpis.optimizedDelayMin(), kpis.onTimeRate(),
            kpis.allocatedOnTimeRate(), kpis.optimizedOnTimeRate(),
            kpis.allocationRate(), kpis.vehicleUtilization(), plans, flagged, warnings);
    }
}
