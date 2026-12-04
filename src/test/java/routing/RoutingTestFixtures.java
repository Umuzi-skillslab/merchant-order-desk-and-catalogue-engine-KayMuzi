
package routing;

import config.RoutingConfig;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Set;

public class RoutingTestFixtures {

    public static RoutingConfig createConfig() {
        return new RoutingConfig(
                // Existing routing configuration
                new BigDecimal("5000.00"),
                Set.of("FNB", "CAPITEC"),
                Set.of("ABSA", "CAPITEC"),
                "PROVIDER_A",
                "PROVIDER_B",
                "PROVIDER_A",

                // Risk amount thresholds
                new BigDecimal("5000.00"),
                new BigDecimal("15000.00"),

                // Risk scoring values
                1,
                2,
                2,
                3,

                // Transaction frequency thresholds
                3,
                5,
                Duration.ofMinutes(5),

                // Overall risk classification thresholds
                2,
                4
        );
    }
}
