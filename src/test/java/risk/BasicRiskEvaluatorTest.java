package risk;

import domain.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import routing.RoutingTestFixtures;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BasicRiskEvaluatorTest {

    private BasicRiskEvaluator evaluator;

    @BeforeEach
    void setUp() {
        evaluator = new BasicRiskEvaluator(
                RoutingTestFixtures.createConfig()
        );
    }


    @Test
    void lowAmountWithNoHistoryReturnsLowRisk() {

        Transaction transaction = new Transaction(
                new BigDecimal("2000.00"),
                "CAPITEC",
                Instant.now()
        );

        assertEquals(
                RiskLevel.LOW,
                evaluator.evaluate(transaction)
        );
    }

    @Test
    void mediumAmountWithNoHistoryReturnsLowRisk() {

        Transaction transaction = new Transaction(
                new BigDecimal("8000.00"),
                "CAPITEC",
                Instant.now()
        );

        assertEquals(
                RiskLevel.LOW,
                evaluator.evaluate(transaction)
        );
    }

    @Test
    void highAmountWithNoHistoryReturnsMediumRisk() {

        Transaction transaction = new Transaction(
                new BigDecimal("20000.00"),
                "CAPITEC",
                Instant.now()
        );

        assertEquals(
                RiskLevel.MEDIUM,
                evaluator.evaluate(transaction)
        );
    }

    @Test
    void frequentTransactionsReturnMediumRisk() {

        Instant now = Instant.now();

        List<Transaction> history = List.of(
                new Transaction(
                        new BigDecimal("1000.00"),
                        "CAPITEC",
                        now.minusSeconds(60)
                ),
                new Transaction(
                        new BigDecimal("1000.00"),
                        "CAPITEC",
                        now.minusSeconds(120)
                )
        );

        Transaction current = new Transaction(
                new BigDecimal("1000.00"),
                "CAPITEC",
                now
        );

        assertEquals(
                RiskLevel.MEDIUM,
                evaluator.evaluate(current, history)
        );
    }

    @Test
    void highFrequencyAndHighAmountReturnHighRisk() {

        Instant now = Instant.now();

        List<Transaction> history = List.of(
                new Transaction(
                        new BigDecimal("1000.00"),
                        "CAPITEC",
                        now.minusSeconds(60)
                ),
                new Transaction(
                        new BigDecimal("1000.00"),
                        "CAPITEC",
                        now.minusSeconds(120)
                ),
                new Transaction(
                        new BigDecimal("1000.00"),
                        "CAPITEC",
                        now.minusSeconds(180)
                ),
                new Transaction(
                        new BigDecimal("1000.00"),
                        "CAPITEC",
                        now.minusSeconds(240)
                )
        );

        Transaction current = new Transaction(
                new BigDecimal("20000.00"),
                "CAPITEC",
                now
        );

        assertEquals(
                RiskLevel.HIGH,
                evaluator.evaluate(current, history)
        );
    }

    @Test
    void transactionsFromDifferentBanksAreNotCounted() {

        Instant now = Instant.now();

        List<Transaction> history = List.of(
                new Transaction(
                        new BigDecimal("1000.00"),
                        "FNB",
                        now.minusSeconds(60)
                ),
                new Transaction(
                        new BigDecimal("1000.00"),
                        "FNB",
                        now.minusSeconds(120)
                )
        );

        Transaction current = new Transaction(
                new BigDecimal("1000.00"),
                "CAPITEC",
                now
        );

        assertEquals(
                RiskLevel.LOW,
                evaluator.evaluate(current, history)
        );
    }

    @Test
    void nullTransactionIsRejected() {

        assertThrows(
                IllegalArgumentException.class,
                () -> evaluator.evaluate(null)
        );
    }
}