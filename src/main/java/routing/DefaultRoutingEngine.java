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

        // Lower priority numbers execute first.
        this.rules.sort(
                Comparator.comparingInt(RoutingRule::priority)
        );

        this.providers = new HashMap<>();

        for (PaymentProvider provider : providers) {

            if (provider == null || provider.getProviderId() == null) {

                throw new IllegalArgumentException(
                        "Provider and provider ID cannot be null");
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

        // STEP 2: Validate bank support first.
        RoutingRule bankRule = rules.stream()
                .filter(rule ->
                        "BANK_SUPPORT".equals(rule.getRuleId()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Bank support rule is missing"));

        appliedRules.add(bankRule.getRuleId());

        if (!bankRule.matches(transaction)) {

            return createDecision(
                    null,
                    "Bank " + transaction.getBank()
                            + " is not supported by either payment provider.",
                    appliedRules,
                    false,
                    riskLevel
            );
        }

        reasons.add(
                "Bank " + transaction.getBank() + " is supported."
        );

        // STEP 3: Evaluate primary routing rules.
        for (RoutingRule rule : rules) {

            if ("BANK_SUPPORT".equals(rule.getRuleId())
                    || "FALLBACK".equals(rule.getRuleId())) {

                continue;
            }

            if (rule.matches(transaction)) {

                appliedRules.add(rule.getRuleId());

                String providerId = rule.getProviderId(transaction);

                PaymentProvider provider = providers.get(providerId);

                if (provider == null) {

                    reasons.add(
                            "No registered provider found for "
                                    + providerId + "."
                    );

                    continue;
                }

                if (provider.isAvailable()) {

                    reasons.add(
                            "Rule " + rule.getRuleId()
                                    + " selected " + providerId
                                    + " based on the transaction policy."
                    );

                    return createDecision(
                            provider,
                            String.join(" ", reasons),
                            appliedRules,
                            false,
                            riskLevel
                    );
                }

                reasons.add(
                        providerId
                                + " is unavailable. Primary routing failed."
                );
            }
        }

        // STEP 4: Attempt fallback.
        RoutingRule fallbackRule = rules.stream()
                .filter(rule ->
                        "FALLBACK".equals(rule.getRuleId()))
                .findFirst()
                .orElse(null);

        if (fallbackRule != null
                && fallbackRule.matches(transaction)) {

            appliedRules.add(fallbackRule.getRuleId());

            String fallbackId =
                    fallbackRule.getProviderId(transaction);

            PaymentProvider fallbackProvider =
                    providers.get(fallbackId);

            if (fallbackProvider != null
                    && fallbackProvider.isAvailable()) {

                reasons.add(
                        "Fallback activated because no primary "
                                + "provider qualified. "
                                + fallbackId + " was selected."
                );

                return createDecision(
                        fallbackProvider,
                        String.join(" ", reasons),
                        appliedRules,
                        true,
                        riskLevel
                );
            }

            reasons.add(
                    "Fallback provider " + fallbackId
                            + " is unavailable or not registered."
            );

            return createDecision(
                    null,
                    String.join(" ", reasons),
                    appliedRules,
                    false,
                    riskLevel
            );
        }

        // STEP 5: No provider could be selected.
        reasons.add(
                "No eligible primary or fallback provider was found."
        );

        return createDecision(
                null,
                String.join(" ", reasons),
                appliedRules,
                false,
                riskLevel
        );
    }

    // STEP 6: Create the routing decision and log the outcome.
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
