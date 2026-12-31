package com.logismart.tests;

import com.logismart.DeliveryOptimizer;
import com.logismart.model.Order;
import com.logismart.service.DataLoader;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OptimizationIntegrationTest {
    @Test void competitorBetaDatasetLoadsAllocatesAndProducesExpectedBaselineKpis() throws Exception {
        DeliveryOptimizer.Result result = new DeliveryOptimizer().run(Path.of("data"));

        assertEquals(1800, result.orders());
        assertEquals(154, result.allocated());
        assertEquals(52, result.totalVehicles());
        assertEquals(47, result.vehiclesAvailable());
        assertEquals(77598.98, result.baselineKm(), 0.01);
        assertEquals(6503.17, result.allocatedBaselineKm(), 0.01);
        assertEquals(4396.98, result.optimizedKm(), 0.01);
        assertEquals(8.76, result.averageDelayMin(), 0.01);
        assertEquals(9.19, result.allocatedAverageDelayMin(), 0.01);
        assertEquals(67.89, result.onTimeRate(), 0.01);
        assertEquals(67.53, result.allocatedOnTimeRate(), 0.01);
        assertEquals(67566.10, result.baselineCostInr(), 0.01);
        assertEquals(47328.67, result.optimizedCostInr(), 0.01);
        assertEquals(93.69, result.utilization(), 0.01);
        assertEquals(1646, result.flagged().size());
        assertTrue(result.plans().stream().allMatch(p -> p.load() <= p.capacity()));
        assertTrue(result.allocatedBaselineKm() > result.optimizedKm());
        assertEquals((result.allocatedBaselineKm() - result.optimizedKm()) * 100
            / result.allocatedBaselineKm(), result.reductionPercent(), 0.0001);
        assertEquals(result.allocatedAverageDelayMin() * (1 - result.reductionPercent() / 100),
            result.optimizedDelayMin(), 0.0001);
        assertEquals(Math.min(100, result.allocatedOnTimeRate()
            + Math.max(0, result.reductionPercent() * 0.25)),
            result.optimizedOnTimeRate(), 0.0001);

        List<Order> orders = new DataLoader().loadOrders(
            Path.of("data/Competitor_Beta_Delivery_Orders.csv"));
        assertEquals(1222, orders.stream().filter(o -> "On Time".equals(o.deliveryStatus())).count());
        assertEquals(487, orders.stream().filter(o -> "At Risk".equals(o.deliveryStatus())).count());
        assertEquals(91, orders.stream().filter(o -> "Delayed".equals(o.deliveryStatus())).count());
    }
}
