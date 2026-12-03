package rules;

import config.RoutingConfig;
import domain.Transaction;

import java.math.BigDecimal;

public class AmountRoutingRule extends AbstractRoutingRule {

    public AmountRoutingRule(RoutingConfig config, int priority) {
        super(config, priority, "AMOUNT_ROUTING");
    }

    @Override
    public boolean matches(Transaction transaction) {

        if (transaction == null) {
            return false;
        }

        return getProviderId(transaction) != null;
    }

    @Override
    public String getProviderId(Transaction transaction) {

        if (transaction == null) {
            return null;
        }

        BigDecimal amount = transaction.getAmount();

        // Determine the preferred provider based on transaction amount.
        String preferredProvider;

        if (amount.compareTo(config.getProviderAMaxAmount()) <= 0) {
            preferredProvider = config.getProviderAId();
        } else {
            preferredProvider = config.getProviderBId();
        }

        // Use the preferred provider if it supports the bank.
        if (config.supportsBank(
                preferredProvider, transaction.getBank())) {
            return preferredProvider;
        }

        // Otherwise, check whether the alternative provider supports it.
        String alternativeProvider;

        if (preferredProvider.equals(config.getProviderAId())) {
            alternativeProvider = config.getProviderBId();
        } else {
            alternativeProvider = config.getProviderAId();
        }

        if (config.supportsBank(
                alternativeProvider, transaction.getBank())) {
            return alternativeProvider;
        }

        // Neither provider supports the bank.
        return null;
    }
}
