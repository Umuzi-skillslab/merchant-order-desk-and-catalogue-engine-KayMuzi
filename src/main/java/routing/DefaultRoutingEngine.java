
package routing;

import config.RoutingConfig;
import domain.Transaction;
import providers.PaymentProvider;
import risk.BasicRiskEvaluator;
import risk.RiskEvaluator;
import risk.RiskLevel;
import rules.RoutingRule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DefaultRoutingEngine implements RoutingEngine {

    private final List<RoutingRule> rules;
    private final Map<String, PaymentProvider> providers;
    private final RiskEvaluator riskEvaluator;
    private final DecisionLogger decisionLogger;

    // Constructor using the shared routing configuration.
    public DefaultRoutingEngine(
            List<RoutingRule> rules,
            List<PaymentProvider> providers,
            RoutingConfig config) {

        this(
                rules,
                providers,
                new BasicRiskEvaluator(config),
                new DecisionLogger()
        );
    }

    // Constructor allowing custom risk evaluator and logger injection.
    public DefaultRoutingEngine(
            List<RoutingRule> rules,
            List<PaymentProvider> providers,
            RiskEvaluator riskEvaluator,
            DecisionLogger decisionLogger) {

        if (rules == null || providers == null
                || riskEvaluator == null || decisionLogger == null) {

            throw new IllegalArgumentException(
                    "Rules, providers, risk evaluator and logger cannot be null");
        }

        this.rules = new ArrayList<>(rules);

        // Validate rules before sorting.
        for (RoutingRule rule : this.rules) {

            if (rule == null
                    || rule.getRuleId() == null
                    || rule.getRuleId().isBlank()) {

                throw new IllegalArgumentException(
                        "Routing rules and rule IDs cannot be null or blank");
            }
        }

        // Lower priority numbers execute first.
        // Equal priorities are resolved alphabetically by rule ID.
        this.rules.sort(
                Comparator.comparingInt(RoutingRule::priority)
                        .thenComparing(RoutingRule::getRuleId)
        );

        this.providers = new HashMap<>();

        // Register providers and prevent duplicate provider IDs.
        for (PaymentProvider provider : providers) {

            if (provider == null
                    || provider.getProviderId() == null
                    || provider.getProviderId().isBlank()) {

                throw new IllegalArgumentException(
                        "Provider and provider ID cannot be null or blank");
            }

            PaymentProvider previous = this.providers.put(
                    provider.getProviderId(),
                    provider
            );

            if (previous != null) {

                throw new IllegalArgumentException(
                        "Duplicate provider ID: "
                                + provider.getProviderId());
            }
        }

        this.riskEvaluator = riskEvaluator;
        this.decisionLogger = decisionLogger;
    }

    // Route a transaction without historical transaction data.
    @Override
    public RouteDecision route(Transaction transaction) {

        return route(transaction, List.of());
    }

    // Route a transaction using historical data for risk evaluation.
    @Override
    public RouteDecision route(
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

        // STEP 1: Evaluate transaction risk.
        RiskLevel riskLevel =
                riskEvaluator.evaluate(transaction, history);

        List<String> appliedRules = new ArrayList<>();
        List<String> reasons = new ArrayList<>();

        // STEP 2: Execute every rule in configured priority order.
        for (RoutingRule rule : rules) {

            boolean matched = rule.matches(transaction);

            if (!matched) {

                reasons.add(
                        "Rule " + rule.getRuleId()
                                + " did not match the transaction."
                );

                continue;
            }

            appliedRules.add(rule.getRuleId());

            String providerId = rule.getProviderId(transaction);

            // Some rules validate conditions without selecting a provider.
            if (providerId == null) {

                reasons.add(
                        "Rule " + rule.getRuleId()
                                + " matched but did not select a provider."
                );

                continue;
            }

            PaymentProvider provider = providers.get(providerId);

            if (provider == null) {

                reasons.add(
                        "Rule " + rule.getRuleId()
                                + " selected " + providerId
                                + ", but that provider is not registered."
                );

                continue;
            }

            if (!provider.isAvailable()) {

                reasons.add(
                        "Provider " + providerId
                                + " selected by rule " + rule.getRuleId()
                                + " is unavailable."
                );

                continue;
            }

            boolean fallbackUsed =
                    "FALLBACK".equals(rule.getRuleId());

            reasons.add(
                    "Rule " + rule.getRuleId()
                            + " selected provider " + providerId
                            + " according to its configured priority."
            );

            return createDecision(
                    provider,
                    String.join(" ", reasons),
                    appliedRules,
                    fallbackUsed,
                    riskLevel
            );
        }

        // STEP 3: No rule selected an available provider.
        reasons.add(
                "No routing rule selected an available provider for bank "
                        + transaction.getBank() + "."
        );

        return createDecision(
                null,
                String.join(" ", reasons),
                appliedRules,
                false,
                riskLevel
        );
    }

    // STEP 4: Create the routing decision and log the outcome.
    private RouteDecision createDecision(
            PaymentProvider provider,
            String reason,
            List<String> appliedRules,
            boolean fallbackUsed,
            RiskLevel riskLevel) {

        RouteDecision decision = new RouteDecision(
                provider,
                reason,
                appliedRules,
                fallbackUsed,
                riskLevel
        );

        decisionLogger.log(decision);

        return decision;
    }
}
