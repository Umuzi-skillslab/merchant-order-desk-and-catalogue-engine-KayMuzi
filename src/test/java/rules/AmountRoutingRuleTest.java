package rules;

import config.RoutingConfig;
import domain.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import routing.RoutingTestFixtures;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class AmountRoutingRuleTest {

    private RoutingConfig config;
    private AmountRoutingRule rule;

    @BeforeEach
    void setUp() {
        config = RoutingTestFixtures.createConfig();
        rule = new AmountRoutingRule(config, 2);
    }

    @Test
    void lowAmountSelectsProviderA() {
        Transaction transaction = new Transaction(
                new BigDecimal("3000.00"),
                "CAPITEC",
                Instant.now()
        );

        assertTrue(rule.matches(transaction));
        assertEquals("PROVIDER_A", rule.getProviderId(transaction));
    }

    @Test
    void highAmountSelectsProviderB() {
        Transaction transaction = new Transaction(
                new BigDecimal("8000.00"),
                "CAPITEC",
                Instant.now()
        );

        assertTrue(rule.matches(transaction));
        assertEquals("PROVIDER_B", rule.getProviderId(transaction));
    }

    @Test
    void amountAtThresholdSelectsProviderA() {
        Transaction transaction = new Transaction(
                new BigDecimal("5000.00"),
                "CAPITEC",
                Instant.now()
        );

        assertTrue(rule.matches(transaction));
        assertEquals("PROVIDER_A", rule.getProviderId(transaction));
    }

    @Test
    void nullTransactionDoesNotMatch() {
        assertFalse(rule.matches(null));
    }
}