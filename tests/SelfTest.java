import com.logismart.DeliveryOptimizer;
import java.nio.file.Path;

/** Dependency-free regression checks for the Competitor Beta dataset. Run with -ea. */
public class SelfTest {
    public static void main(String[] args) throws Exception {
        var result = new DeliveryOptimizer().run(Path.of("data"));
        assert result.orders() == 1800 : "Expected 1800 Beta orders";
        assert result.allocated() == 154 : "Unexpected Beta allocation count: " + result.allocated();
        assert Math.abs(result.baselineKm() - 77598.98) < 0.01 : "Unexpected Beta baseline: " + result.baselineKm();
        assert Math.abs(result.allocatedBaselineKm() - 6503.17) < 0.01
            : "Unexpected allocated-order baseline: " + result.allocatedBaselineKm();
        assert Math.abs(result.onTimeRate() - 67.89) < 0.01 : "Unexpected Beta on-time rate: " + result.onTimeRate();
        assert result.flagged().size() == 1646 : "Unexpected flagged count: " + result.flagged().size();
        for (var p : result.plans()) assert p.load() <= p.capacity() : "Capacity exceeded for " + p.vehicleId();
        assert result.warnings().size() == result.flagged().size()
            : "Unexpected validation warnings: " + result.warnings();
        System.out.println("PASS: Beta totals, matched-scope distance, allocation, capacity and explicit flags.");
        System.out.printf(java.util.Locale.US,
            "All-order baseline=%.2f km; allocated baseline=%.2f km; optimized allocated=%.2f km; reduction=%.2f%%%n",
            result.baselineKm(), result.allocatedBaselineKm(), result.optimizedKm(),
            result.reductionPercent());
    }
}
