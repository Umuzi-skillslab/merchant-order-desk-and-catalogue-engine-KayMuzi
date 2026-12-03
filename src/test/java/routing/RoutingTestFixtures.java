package routing;

import config.RoutingConfig;

import java.math.BigDecimal;
import java.util.Set;

public class RoutingTestFixtures {

    public static RoutingConfig createConfig() {
        return new RoutingConfig(
                new BigDecimal("5000.00"),
                Set.of("FNB", "CAPITEC"),
                Set.of("ABSA", "CAPITEC"),
                "PROVIDER_A",
                "PROVIDER_B",
                "PROVIDER_A"
        );
    }
}