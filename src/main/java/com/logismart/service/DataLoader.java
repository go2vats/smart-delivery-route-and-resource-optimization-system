package com.logismart.service;

import com.logismart.model.Order;
import com.logismart.model.Vehicle;
import com.logismart.util.CsvUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DataLoader {
    public List<Order> loadOrders(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path);
        if (lines.size() < 2) throw new IOException("Order dataset is empty");
        String[] header = CsvUtils.splitRow(lines.get(0));
        Map<String, Integer> c = CsvUtils.headerIndex(header);
        boolean beta = c.containsKey("Package_Weight_Kg");
        CsvUtils.requireHeaders(c, beta
            ? List.of("Order_ID", "Origin_Hub", "Destination_Zone", "Package_Weight_Kg",
                "Priority", "Required_Vehicle_Type", "Existing_Planned_Distance_Km", "Delay_Min", "Delivery_Status")
            : List.of("Order_ID", "Destination_Zone", "Load_Units", "Priority", "Vehicle_Type_Required"));
        List<Order> orders = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) continue;
            String[] f = CsvUtils.splitRow(lines.get(i));
            if (beta) {
                orders.add(new Order(CsvUtils.value(f, c, "Order_ID", i + 1), CsvUtils.value(f, c, "Origin_Hub", i + 1),
                    CsvUtils.value(f, c, "Destination_Zone", i + 1), CsvUtils.number(f, c, "Package_Weight_Kg", i + 1),
                    CsvUtils.value(f, c, "Priority", i + 1), CsvUtils.value(f, c, "Required_Vehicle_Type", i + 1),
                    CsvUtils.number(f, c, "Existing_Planned_Distance_Km", i + 1), CsvUtils.number(f, c, "Delay_Min", i + 1),
                    CsvUtils.value(f, c, "Delivery_Status", i + 1)));
            } else {
                orders.add(new Order(CsvUtils.value(f, c, "Order_ID", i + 1), "A",
                    CsvUtils.value(f, c, "Destination_Zone", i + 1),
                    CsvUtils.number(f, c, "Load_Units", i + 1), CsvUtils.value(f, c, "Priority", i + 1),
                    CsvUtils.value(f, c, "Vehicle_Type_Required", i + 1), 0, 0, "On Time"));
            }
        }
        return orders;
    }

    public List<Vehicle> loadVehicles(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path);
        if (lines.size() < 2) throw new IOException("Vehicle dataset is empty");
        String[] header = CsvUtils.splitRow(lines.get(0));
        Map<String, Integer> c = CsvUtils.headerIndex(header);
        boolean beta = c.containsKey("Capacity_Kg");
        CsvUtils.requireHeaders(c, beta
            ? List.of("Vehicle_ID", "Hub", "Vehicle_Type", "Capacity_Kg", "Cost_per_Km_INR", "Availability", "Max_Working_Minutes")
            : List.of("Vehicle_ID", "Vehicle_Type", "Capacity_Units", "Available"));
        List<Vehicle> vehicles = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) continue;
            String[] f = CsvUtils.splitRow(lines.get(i));
            if (beta) {
                vehicles.add(new Vehicle(CsvUtils.value(f, c, "Vehicle_ID", i + 1), CsvUtils.value(f, c, "Hub", i + 1),
                    CsvUtils.value(f, c, "Vehicle_Type", i + 1), CsvUtils.number(f, c, "Capacity_Kg", i + 1),
                    CsvUtils.number(f, c, "Cost_per_Km_INR", i + 1),
                    CsvUtils.value(f, c, "Availability", i + 1).equalsIgnoreCase("Available"),
                    CsvUtils.integer(f, c, "Max_Working_Minutes", i + 1)));
            } else {
                vehicles.add(new Vehicle(CsvUtils.value(f, c, "Vehicle_ID", i + 1), "A",
                    CsvUtils.value(f, c, "Vehicle_Type", i + 1),
                    CsvUtils.number(f, c, "Capacity_Units", i + 1), 11,
                    CsvUtils.value(f, c, "Available", i + 1).equalsIgnoreCase("Yes"), 480));
            }
        }
        return vehicles;
    }

    public Map<String, Map<String, Double>> loadDistances(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path);
        if (lines.size() < 2) throw new IOException("Distance matrix is empty");
        String[] header = CsvUtils.splitRow(lines.get(0));
        if (header.length < 2 || header[0].isBlank()) throw new IOException("Distance matrix header is malformed");
        Map<String, Map<String, Double>> matrix = new LinkedHashMap<>();
        for (int r = 1; r < lines.size(); r++) {
            if (lines.get(r).isBlank()) continue;
            String[] f = CsvUtils.splitRow(lines.get(r));
            if (f.length != header.length) throw new IOException("Malformed distance row " + (r + 1) +
                ": expected " + header.length + " columns, got " + f.length);
            String from = f[0].trim().replace(" (Depot)", "");
            if (from.isBlank()) throw new IOException("Missing distance origin on row " + (r + 1));
            Map<String, Double> row = new LinkedHashMap<>();
            for (int j = 1; j < header.length && j < f.length; j++) {
                String to = header[j].trim().replace(" (Depot)", "");
                row.put(to, CsvUtils.parseDouble(f[j], "distance " + from + " -> " + to, r + 1));
            }
            if (matrix.putIfAbsent(from, row) != null) throw new IOException("Duplicate distance origin: " + from);
        }
        return matrix;
    }
}
