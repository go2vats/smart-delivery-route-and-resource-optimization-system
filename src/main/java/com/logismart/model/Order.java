package com.logismart.model;

public record Order(
    String id,
    String originHub,
    String zone,
    double weightKg,
    String priority,
    String vehicleType,
    double baselineDistanceKm,
    double delayMin,
    String deliveryStatus
) {}
