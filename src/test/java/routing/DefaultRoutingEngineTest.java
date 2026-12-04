package routing;

import config.RoutingConfig;
import domain.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import providers.PaymentProvider;
import providers.ProviderA;
import providers.ProviderB;
import rules.AmountRoutingRule;
import rules.BankSupportRule;
import rules.FallbackRule;
import rules.RoutingRule;
import risk.RiskLevel;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DefaultRoutingEngineTest {

    private RoutingConfig config;
    private ProviderA providerA;
    private ProviderB providerB;
    private DefaultRoutingEngine engine;

    @BeforeEach
    void setUp() {

        config = RoutingTestFixtures.createConfig();

        providerA = new ProviderA();
        providerB = new ProviderB();

        List<RoutingRule> rules = List.of(
                new BankSupportRule(config, 1),
                new AmountRoutingRule(config, 2),
                new FallbackRule(config, 99)
        );

        List<PaymentProvider> providers = List.of(
                providerA,
                providerB
        );

        engine = new DefaultRoutingEngine(rules, providers, config);
    }

    @Test
    void lowAmountRoutesToProviderA() {

        Transaction transaction = new Transaction(
                new BigDecimal("3000.00"),
                "CAPITEC",
                Instant.now()
        );

        RouteDecision decision = engine.route(transaction);

        assertNotNull(decision.getSelectedProvider());
        assertEquals("PROVIDER_A",
                decision.getSelectedProvider().getProviderId());

        assertFalse(decision.isFallbackUsed());
        assertTrue(decision.getAppliedRules().contains("BANK_SUPPORT"));
        assertTrue(decision.getAppliedRules().contains("AMOUNT_ROUTING"));
    }

    @Test
    void highAmountRoutesToProviderB() {

        Transaction transaction = new Transaction(
                new BigDecimal("8000.00"),
                "CAPITEC",
                Instant.now()
        );

        RouteDecision decision = engine.route(transaction);

        assertNotNull(decision.getSelectedProvider());
        assertEquals("PROVIDER_B",
                decision.getSelectedProvider().getProviderId());

        assertFalse(decision.isFallbackUsed());
    }

    @Test
    void unsupportedBankDoesNotUseFallback() {

        Transaction transaction = new Transaction(
                new BigDecimal("3000.00"),
                "STANDARD_BANK",
                Instant.now()
        );

        RouteDecision decision = engine.route(transaction);

        assertNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("STANDARD_BANK"));
    }

    @Test
    void unavailablePrimaryProviderUsesFallback() {

        providerB.setAvailable(false);

        Transaction transaction = new Transaction(
                new BigDecimal("8000.00"),
                "CAPITEC",
                Instant.now()
        );

        RouteDecision decision = engine.route(transaction);

        assertNotNull(decision.getSelectedProvider());
        assertEquals("PROVIDER_A",
                decision.getSelectedProvider().getProviderId());

        assertTrue(decision.isFallbackUsed());
        assertTrue(decision.getAppliedRules().contains("FALLBACK"));
    }

    @Test
    void lowRiskTransactionIsIdentifiedCorrectly() {

        Transaction transaction = new Transaction(
                new BigDecimal("3000.00"),
                "CAPITEC",
                Instant.now()
        );

        RouteDecision decision = engine.route(transaction, List.of());

        assertEquals(RiskLevel.LOW, decision.getRiskLevel());
        assertEquals("PROVIDER_A",
                decision.getSelectedProvider().getProviderId());
    }

    @Test
    void highAmountProducesMediumRisk() {

        Transaction transaction = new Transaction(
                new BigDecimal("20000.00"),
                "CAPITEC",
                Instant.now()
        );

        RouteDecision decision = engine.route(transaction, List.of());

        assertEquals(RiskLevel.MEDIUM, decision.getRiskLevel());
        assertEquals("PROVIDER_B",
                decision.getSelectedProvider().getProviderId());
    }

    @Test
    void repeatedTransactionsProduceMediumRisk() {

        Instant now = Instant.now();

        Transaction transaction = new Transaction(
                new BigDecimal("3000.00"),
                "CAPITEC",
                now
        );

        List<Transaction> history = List.of(
                new Transaction(
                        new BigDecimal("1000.00"),
                        "CAPITEC",
                        now.minusSeconds(60)
                ),
                new Transaction(
                        new BigDecimal("1500.00"),
                        "CAPITEC",
                        now.minusSeconds(120)
                )
        );

        RouteDecision decision = engine.route(transaction, history);

        assertEquals(RiskLevel.MEDIUM, decision.getRiskLevel());
        assertEquals("PROVIDER_A",
                decision.getSelectedProvider().getProviderId());
    }

    @Test
    void highAmountAndHighTransactionFrequencyProduceHighRisk() {

        Instant now = Instant.now();

        Transaction transaction = new Transaction(
                new BigDecimal("20000.00"),
                "CAPITEC",
                now
        );

        List<Transaction> history = List.of(
                new Transaction(
                        new BigDecimal("1000.00"),
                        "CAPITEC",
                        now.minusSeconds(60)
                ),
                new Transaction(
                        new BigDecimal("1500.00"),
                        "CAPITEC",
                        now.minusSeconds(120)
                ),
                new Transaction(
                        new BigDecimal("2000.00"),
                        "CAPITEC",
                        now.minusSeconds(180)
                ),
                new Transaction(
                        new BigDecimal("2500.00"),
                        "CAPITEC",
                        now.minusSeconds(240)
                )
        );

        RouteDecision decision = engine.route(transaction, history);

        assertEquals(RiskLevel.HIGH, decision.getRiskLevel());
        assertEquals("PROVIDER_B",
                decision.getSelectedProvider().getProviderId());
    }

    @Test
    void lowAmountUsesProviderBWhenProviderADoesNotSupportBank() {

        Transaction transaction = new Transaction(
                new BigDecimal("3000.00"),
                "ABSA",
                Instant.now()
        );

        RouteDecision decision = engine.route(transaction);

        assertNotNull(decision.getSelectedProvider());
        assertEquals("PROVIDER_B",
                decision.getSelectedProvider().getProviderId());

        assertFalse(decision.isFallbackUsed());
        assertTrue(decision.getAppliedRules().contains("AMOUNT_ROUTING"));
    }

    @Test
    void highAmountUsesProviderAWhenProviderBDoesNotSupportBank() {

        Transaction transaction = new Transaction(
                new BigDecimal("8000.00"),
                "FNB",
                Instant.now()
        );

        RouteDecision decision = engine.route(transaction);

        assertNotNull(decision.getSelectedProvider());
        assertEquals("PROVIDER_A",
                decision.getSelectedProvider().getProviderId());

        assertFalse(decision.isFallbackUsed());
        assertTrue(decision.getAppliedRules().contains("AMOUNT_ROUTING"));
    }

}