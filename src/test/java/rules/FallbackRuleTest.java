package rules;

import config.RoutingConfig;
import domain.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import routing.RoutingTestFixtures;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class FallbackRuleTest {

    private RoutingConfig config;
    private FallbackRule rule;

    @BeforeEach
    void setUp() {
        config = RoutingTestFixtures.createConfig();
        rule = new FallbackRule(config, 99);
    }

    @Test
    void fallbackMatchesWhenConfiguredProviderSupportsBank() {
        Transaction transaction = new Transaction(
                new BigDecimal("8000.00"),
                "CAPITEC",
                Instant.now()
        );

        assertTrue(rule.matches(transaction));
        assertEquals("PROVIDER_A", rule.getProviderId(transaction));
    }

    @Test
    void fallbackDoesNotMatchUnsupportedBank() {
        Transaction transaction = new Transaction(
                new BigDecimal("8000.00"),
                "STANDARD_BANK",
                Instant.now()
        );

        assertFalse(rule.matches(transaction));
    }

    @Test
    void nullTransactionDoesNotMatch() {
        assertFalse(rule.matches(null));
    }
}