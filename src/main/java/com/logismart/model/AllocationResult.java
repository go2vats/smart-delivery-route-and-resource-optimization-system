package com.logismart.model;

import java.util.List;

public record AllocationResult(
    List<UnallocatedOrder> unallocated,
    java.util.Map<String, List<Order>> assignments
) {}
