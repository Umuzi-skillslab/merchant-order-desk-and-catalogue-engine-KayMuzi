package risk;

import config.RoutingConfig;
import domain.Transaction;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

public class BasicRiskEvaluator implements RiskEvaluator {

    private final RoutingConfig config;

    public BasicRiskEvaluator(RoutingConfig config) {

        if (config == null) {
            throw new IllegalArgumentException(
                    "Routing configuration cannot be null");
        }

        this.config = config;
    }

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

        if (riskScore >= config.getHighRiskThreshold()) {
            return RiskLevel.HIGH;
        }

        if (riskScore >= config.getMediumRiskThreshold()) {
            return RiskLevel.MEDIUM;
        }

        return RiskLevel.LOW;
    }

    private int calculateAmountRisk(Transaction transaction) {

        BigDecimal amount = transaction.getAmount();

        if (amount.compareTo(config.getHighAmountThreshold()) > 0) {
            return config.getHighAmountScore();
        }

        if (amount.compareTo(config.getMediumAmountThreshold()) > 0) {
            return config.getMediumAmountScore();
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
                            && difference.compareTo(
                            config.getFrequencyWindow()) <= 0;
                })
                .count();

        // Include the current transaction in the count.
        long totalTransactions = recentTransactions + 1;

        if (totalTransactions >= config.getHighFrequencyCount()) {
            return config.getHighFrequencyScore();
        }

        if (totalTransactions >= config.getMediumFrequencyCount()) {
            return config.getMediumFrequencyScore();
        }

        return 0;
    }
}
