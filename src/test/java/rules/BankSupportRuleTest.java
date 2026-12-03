package rules;

import config.RoutingConfig;
import domain.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import routing.RoutingTestFixtures;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class BankSupportRuleTest {

    private BankSupportRule rule;

    @BeforeEach
    void setUp() {
        RoutingConfig config = RoutingTestFixtures.createConfig();
        rule = new BankSupportRule(config, 1);
    }

    @Test
    void supportedBankMatches() {
        Transaction transaction = new Transaction(
                new BigDecimal("2000.00"),
                "FNB",
                Instant.now()
        );

        assertTrue(rule.matches(transaction));
    }

    @Test
    void bankSupportedByProviderBMatches() {
        Transaction transaction = new Transaction(
                new BigDecimal("2000.00"),
                "ABSA",
                Instant.now()
        );

        assertTrue(rule.matches(transaction));
    }

    @Test
    void unsupportedBankDoesNotMatch() {
        Transaction transaction = new Transaction(
                new BigDecimal("2000.00"),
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