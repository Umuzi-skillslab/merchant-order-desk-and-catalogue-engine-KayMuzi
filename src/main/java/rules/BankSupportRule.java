package rules;

import config.RoutingConfig;
import domain.Transaction;

public class BankSupportRule extends AbstractRoutingRule {

    public BankSupportRule(RoutingConfig config, int priority) {
        super(config, priority, "BANK_SUPPORT");
    }

    @Override
    public boolean matches(Transaction transaction) {
        return transaction != null
                && config.isBankSupported(transaction.getBank());
    }

    @Override
    public String getProviderId(Transaction transaction) {
        return null;
    }
}
