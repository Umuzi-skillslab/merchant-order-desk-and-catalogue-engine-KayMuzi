package routing;

import providers.PaymentProvider;
import risk.RiskLevel;

import java.util.List;

public class RouteDecision {

    private final PaymentProvider selectedProvider;
    private final String reason;
    private final List<String> appliedRules;
    private final boolean fallbackUsed;
    private final RiskLevel riskLevel;

    public RouteDecision(
            PaymentProvider selectedProvider,
            String reason,
            List<String> appliedRules,
            boolean fallbackUsed,
            RiskLevel riskLevel) {

        this.selectedProvider = selectedProvider;
        this.reason = reason;
        this.appliedRules = appliedRules == null
                ? List.of()
                : List.copyOf(appliedRules);
        this.fallbackUsed = fallbackUsed;
        this.riskLevel = riskLevel;
    }

    public PaymentProvider getSelectedProvider() {
        return selectedProvider;
    }

    public String getReason() {
        return reason;
    }

    public List<String> getAppliedRules() {
        return appliedRules;
    }

    public boolean isFallbackUsed() {
        return fallbackUsed;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }
}

