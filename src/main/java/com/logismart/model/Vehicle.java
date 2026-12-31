package com.logismart.model;

public record Vehicle(
    String id,
    String hub,
    String type,
    double capacityKg,
    double costPerKm,
    boolean available,
    int maxWorkingMinutes
) {}
