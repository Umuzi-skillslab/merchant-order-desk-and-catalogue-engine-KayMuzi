package rules;

import domain.Transaction;

public interface RoutingRule {

    boolean matches(Transaction transaction);

    int priority();

    String getRuleId();

    String getProviderId(Transaction transaction);
}
