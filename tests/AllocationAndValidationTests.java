package com.logismart.tests;

import com.logismart.model.AllocationResult;
import com.logismart.model.Order;
import com.logismart.model.Vehicle;
import com.logismart.service.AllocationService;
import com.logismart.service.DataLoader;
import com.logismart.service.RouteOptimizer;
import com.logismart.service.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AllocationAndValidationTests {
    @TempDir Path tempDir;

    private static Map<String, Map<String, Double>> matrix() {
        Map<String, Map<String, Double>> m = new LinkedHashMap<>();
        m.put("A", Map.of("A", 0.0, "B", 4.0, "C", 6.0));
        m.put("B", Map.of("A", 4.0, "B", 0.0, "C", 3.0));
        m.put("C", Map.of("A", 6.0, "B", 3.0, "C", 0.0));
        return m;
    }

    @Test void tc01_validOrderIsAssignedToAvailableCompatibleVehicle() {
        Order order = order("O1", "B", 4, "High", "Van");
        Vehicle vehicle = vehicle("V1", "Van", 10, true);

        AllocationResult result = new AllocationService().allocate(List.of(order), List.of(vehicle), matrix());

        assertTrue(result.unallocated().isEmpty());
        assertEquals(List.of(order), result.assignments().get("V1"));
    }

    @Test void tc02_maintenanceVehicleIsSkippedForAvailableCompatibleVehicle() {
        Order order = order("O2", "B", 4, "High", "Van");
        Vehicle maintenance = vehicle("V1", "Van", 10, false);
        Vehicle available = vehicle("V2", "Van", 10, true);

        AllocationResult result = new AllocationService().allocate(
            List.of(order), List.of(maintenance, available), matrix());

        assertTrue(result.assignments().get("V1").isEmpty());
        assertEquals(List.of(order), result.assignments().get("V2"));
        assertTrue(result.unallocated().isEmpty());
    }

    @Test void tc02b_orderIsFlaggedWhenOnlyMatchingVehicleIsInMaintenance() {
        Order order = order("O2B", "B", 4, "High", "Van");
        AllocationResult result = new AllocationService().allocate(
            List.of(order), List.of(vehicle("V1", "Van", 10, false)), matrix());

        assertEquals("No Available Vehicle", result.unallocated().get(0).reason());
    }

    @Test void tc03_overweightOrderIsFlaggedAsExceedsCapacity() {
        Order order = order("O3", "B", 11, "High", "Van");
        AllocationResult result = new AllocationService().allocate(
            List.of(order), List.of(vehicle("V1", "Van", 10, true)), matrix());

        assertEquals("Exceeds Capacity", result.unallocated().get(0).reason());
    }

    @Test void tc03b_incompatibleVehicleTypeIsFlagged() {
        Order order = order("O3B", "B", 2, "High", "Bike");
        AllocationResult result = new AllocationService().allocate(
            List.of(order), List.of(vehicle("V1", "Van", 10, true)), matrix());

        assertEquals("Incompatible Vehicle Type", result.unallocated().get(0).reason());
    }

    @Test void tc04_negativeWeightAndMissingFieldsAreReported() {
        Order bad = new Order("", "A", "B", -1, "Low", "Van", 0, 0, "On Time");
        Vehicle badVehicle = new Vehicle("", "A", "Van", 0, 11, true, 480);

        List<String> errors = new Validator().validate(List.of(bad), List.of(badVehicle), matrix());

        assertTrue(errors.stream().anyMatch(e -> e.contains("Missing Order_ID")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("Non-positive package weight")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("Missing Vehicle_ID")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("Non-positive capacity")));
    }

    @Test void tc04b_nonNumericDistanceIsRejectedWithRowAndField() throws IOException {
        Path file = tempDir.resolve("distance.csv");
        Files.writeString(file, "From/To,A,B\nA,0,not-a-number\nB,5,0\n");

        IOException error = assertThrows(IOException.class, () -> new DataLoader().loadDistances(file));

        assertTrue(error.getMessage().contains("distance A -> B"));
        assertTrue(error.getMessage().contains("row 2"));
    }

    @Test void tc04c_malformedDistanceRowIsRejected() throws IOException {
        Path file = tempDir.resolve("ragged-distance.csv");
        Files.writeString(file, "From/To,A,B\nA,0\n");

        IOException error = assertThrows(IOException.class, () -> new DataLoader().loadDistances(file));

        assertTrue(error.getMessage().contains("Malformed distance row 2"));
    }

    @Test void tc05_duplicateOrderIdsAreDetected() {
        Order first = order("DUP", "B", 2, "High", "Van");
        Order second = order("DUP", "C", 2, "Low", "Van");

        List<String> errors = new Validator().validate(List.of(first, second),
            List.of(vehicle("V1", "Van", 10, true)), matrix());

        assertTrue(errors.stream().anyMatch(e -> e.equals("Duplicate Order_ID: DUP")));
    }

    @Test void tc06_orderWithMissingMatrixEdgeIsFlaggedNoFeasibleRoute() {
        Order order = order("O6", "Missing", 2, "High", "Van");
        AllocationResult result = new AllocationService().allocate(
            List.of(order), List.of(vehicle("V1", "Van", 10, true)), matrix());

        assertEquals("No Feasible Route", result.unallocated().get(0).reason());
    }

    @Test void tc07_fiveOrderTwoVehicleSubsetMatchesHandCalculatedDistance() {
        Vehicle v1 = vehicle("V1", "Van", 10, true);
        Vehicle v2 = vehicle("V2", "Van", 10, true);
        Map<String, List<Order>> assignments = Map.of(
            "V1", List.of(order("1", "B", 1, "High", "Van"), order("2", "C", 1, "Low", "Van")),
            "V2", List.of(order("3", "C", 1, "High", "Van"), order("4", "B", 1, "Medium", "Van"),
                order("5", "B", 1, "Low", "Van")));

        List<RouteOptimizer.VehicleRoute> routes =
            new RouteOptimizer().optimize(List.of(v1, v2), assignments, matrix());

        assertEquals(List.of("B", "C"), routes.get(0).optimizedRoute());
        assertEquals(13.0, routes.get(0).optimizedKm(), 0.001);
        assertEquals(List.of("B", "B", "C"), routes.get(1).optimizedRoute());
        assertEquals(13.0, routes.get(1).optimizedKm(), 0.001);
        assertEquals(26.0, routes.stream().mapToDouble(RouteOptimizer.VehicleRoute::optimizedKm).sum(), 0.001);
    }

    @Test void tc08_insufficientCapacityIsFlaggedWhenMatchingVehicleIsPartiallyFull() {
        Vehicle vehicle = vehicle("V1", "Van", 10, true);
        Order first = order("O8A", "B", 9, "High", "Van");
        Order second = order("O8B", "B", 2, "High", "Van");

        AllocationResult result = new AllocationService().allocate(
            List.of(first, second), List.of(vehicle), matrix());

        assertEquals(List.of(first), result.assignments().get("V1"));
        assertEquals("Insufficient Capacity", result.unallocated().get(0).reason());
    }

    @Test void tc09_duplicateVehicleIdsAreDetected() {
        Vehicle first = vehicle("DUP-V", "Van", 10, true);
        Vehicle second = vehicle("DUP-V", "Van", 10, true);

        List<String> errors = new Validator().validate(
            List.of(order("O9", "B", 2, "High", "Van")), List.of(first, second), matrix());

        assertTrue(errors.stream().anyMatch(e -> e.equals("Duplicate Vehicle_ID: DUP-V")));
    }

    @Test void tc10_missingDistanceOriginIsRejected() throws IOException {
        Path file = tempDir.resolve("missing-distance-origin.csv");
        Files.writeString(file, "From/To,A,B\nA,0,4\n,5,0\n");

        IOException error = assertThrows(IOException.class, () -> new DataLoader().loadDistances(file));

        assertTrue(error.getMessage().contains("Missing distance origin"));
    }

    @Test void tc11_emptyOrderDatasetIsRejected() throws IOException {
        Path file = tempDir.resolve("empty-orders.csv");
        Files.writeString(file, "Order_ID,Destination_Zone,Load_Units,Priority,Vehicle_Type_Required\n");

        IOException error = assertThrows(IOException.class, () -> new DataLoader().loadOrders(file));

        assertEquals("Order dataset is empty", error.getMessage());
    }

    @Test void tc12_duplicateMatrixOriginIsRejected() throws IOException {
        Path file = tempDir.resolve("duplicate-distance-origin.csv");
        Files.writeString(file, "From/To,A,B\nA,0,4\nA,4,0\n");

        IOException error = assertThrows(IOException.class, () -> new DataLoader().loadDistances(file));

        assertTrue(error.getMessage().contains("Duplicate distance origin: A"));
    }

    @Test void tc13_emptyDistanceMatrixIsRejected() throws IOException {
        Path file = tempDir.resolve("empty-distance.csv");
        Files.writeString(file, "From/To,A,B\n");

        IOException error = assertThrows(IOException.class, () -> new DataLoader().loadDistances(file));

        assertEquals("Distance matrix is empty", error.getMessage());
    }

    @Test void tc14_missingRequiredVehicleHeaderIsRejected() throws IOException {
        Path file = tempDir.resolve("missing-vehicle-header.csv");
        Files.writeString(file, "Vehicle_ID,Hub,Vehicle_Type,Capacity_Kg,Cost_per_Km_INR,Availability\nV1,A,Van,10,11,Available\n");

        IOException error = assertThrows(IOException.class, () -> new DataLoader().loadVehicles(file));

        assertTrue(error.getMessage().contains("Missing required columns: Max_Working_Minutes"));
    }

    @Test void tc15_highPriorityOrderIsConsideredBeforeLowPriorityOrder() {
        Vehicle vehicle = vehicle("V1", "Van", 5, true);
        Order low = order("LOW", "B", 3, "Low", "Van");
        Order high = order("HIGH", "C", 3, "High", "Van");

        AllocationResult result = new AllocationService().allocate(
            List.of(low, high), List.of(vehicle), matrix());

        assertEquals(List.of(high), result.assignments().get("V1"));
        assertEquals("LOW", result.unallocated().get(0).orderId());
    }

    @Test void tc16_sameHubVehicleIsPreferredWhenCapacityIsEqual() {
        Vehicle north = new Vehicle("VN", "A", "Van", 10, 11, true, 480);
        Vehicle south = new Vehicle("VS", "C", "Van", 10, 11, true, 480);
        Order order = new Order("O16", "A", "B", 2, "High", "Van", 10, 0, "On Time");

        AllocationResult result = new AllocationService().allocate(
            List.of(order), List.of(south, north), matrix());

        assertEquals(List.of(order), result.assignments().get("VN"));
    }

    private static Order order(String id, String zone, double weight, String priority, String type) {
        return new Order(id, "A", zone, weight, priority, type, 10, 0, "On Time");
    }

    private static Vehicle vehicle(String id, String type, double capacity, boolean available) {
        return new Vehicle(id, "A", type, capacity, 11, available, 480);
    }
}
