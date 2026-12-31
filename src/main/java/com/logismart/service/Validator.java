package com.logismart.service;

import com.logismart.model.Order;
import com.logismart.model.Vehicle;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Validator {
    public List<String> validate(List<Order> orders, List<Vehicle> vehicles,
                                  Map<String, Map<String, Double>> distances) {
        List<String> errors = new ArrayList<>();
        Set<String> orderIds = new HashSet<>();
        for (Order o : orders) {
            if (o.id().isBlank()) errors.add("Missing Order_ID");
            else if (!orderIds.add(o.id())) errors.add("Duplicate Order_ID: " + o.id());
            if (o.weightKg() <= 0) errors.add("Non-positive package weight on " + o.id());
            if (!distances.containsKey(o.originHub()) ||
                !distances.get(o.originHub()).containsKey(o.zone())) {
                errors.add("Missing feasible route entry for " + o.id() + ": " + o.zone());
            }
        }
        Set<String> vehicleIds = new HashSet<>();
        for (Vehicle v : vehicles) {
            if (v.id().isBlank()) errors.add("Missing Vehicle_ID");
            else if (!vehicleIds.add(v.id())) errors.add("Duplicate Vehicle_ID: " + v.id());
            if (v.capacityKg() <= 0) errors.add("Non-positive capacity on " + v.id());
        }
        return errors;
    }
}
