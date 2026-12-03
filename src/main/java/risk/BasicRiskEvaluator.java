package risk;

import domain.Transaction;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

public class BasicRiskEvaluator implements RiskEvaluator {

    private static final BigDecimal MEDIUM_AMOUNT_THRESHOLD =
            new BigDecimal("5000.00");

    private static final BigDecimal HIGH_AMOUNT_THRESHOLD =
            new BigDecimal("15000.00");

    private static final int MEDIUM_AMOUNT_SCORE = 1;
    private static final int HIGH_AMOUNT_SCORE = 2;

    private static final int MEDIUM_FREQUENCY_SCORE = 2;
    private static final int HIGH_FREQUENCY_SCORE = 3;

    private static final int MEDIUM_FREQUENCY_COUNT = 3;
    private static final int HIGH_FREQUENCY_COUNT = 5;

    private static final int MEDIUM_RISK_THRESHOLD = 2;
    private static final int HIGH_RISK_THRESHOLD = 4;

    private static final Duration FREQUENCY_WINDOW =
            Duration.ofMinutes(5);

    @Override
    public RiskLevel evaluate(Transaction transaction) {
        return evaluate(transaction, List.of());
    }

    @Override
    public RiskLevel evaluate(
            Transaction transaction,
            List<Transaction> history) {

        if (transaction == null) {
            throw new IllegalArgumentException(
                    "Transaction cannot be null");
        }

        if (history == null) {
            throw new IllegalArgumentException(
                    "Transaction history cannot be null");
        }

        int riskScore = calculateAmountRisk(transaction)
                + calculateFrequencyRisk(transaction, history);

        if (riskScore >= HIGH_RISK_THRESHOLD) {
            return RiskLevel.HIGH;
        }

        if (riskScore >= MEDIUM_RISK_THRESHOLD) {
            return RiskLevel.MEDIUM;
        }

        return RiskLevel.LOW;
    }

    private int calculateAmountRisk(Transaction transaction) {

        BigDecimal amount = transaction.getAmount();

        if (amount.compareTo(HIGH_AMOUNT_THRESHOLD) > 0) {
            return HIGH_AMOUNT_SCORE;
        }

        if (amount.compareTo(MEDIUM_AMOUNT_THRESHOLD) > 0) {
            return MEDIUM_AMOUNT_SCORE;
        }

        return 0;
    }

    private int calculateFrequencyRisk(
            Transaction transaction,
            List<Transaction> history) {

        Instant currentTime = transaction.getTimestamp();

        long recentTransactions = history.stream()
                .filter(previous -> previous != null)
                .filter(previous ->
                        previous.getBank().equalsIgnoreCase(
                                transaction.getBank()))
                .filter(previous -> {
                    Duration difference = Duration.between(
                            previous.getTimestamp(), currentTime);

                    return !difference.isNegative()
                            && difference.compareTo(FREQUENCY_WINDOW) <= 0;
                })
                .count();

        // Include the current transaction in the count.
        long totalTransactions = recentTransactions + 1;

        if (totalTransactions >= HIGH_FREQUENCY_COUNT) {
            return HIGH_FREQUENCY_SCORE;
        }

        if (totalTransactions >= MEDIUM_FREQUENCY_COUNT) {
            return MEDIUM_FREQUENCY_SCORE;
        }

        return 0;
    }
}