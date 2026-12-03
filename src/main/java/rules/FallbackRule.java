package rules;

import config.RoutingConfig;
import domain.Transaction;

public class FallbackRule extends AbstractRoutingRule {

    public FallbackRule(RoutingConfig config, int priority) {
        super(config, priority, "FALLBACK");
    }

    @Override
    public boolean matches(Transaction transaction) {

        if (transaction == null) {
            return false;
        }

        String fallbackProvider = config.getFallbackProviderId();

        return config.isBankSupported(transaction.getBank())
                && config.supportsBank(fallbackProvider, transaction.getBank());
    }

    @Override
    public String getProviderId(Transaction transaction) {
        return config.getFallbackProviderId();
    }
}