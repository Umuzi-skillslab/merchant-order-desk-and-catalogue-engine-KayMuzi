
package routing;

import providers.PaymentProvider;

public class DecisionLogger {

    public void log(RouteDecision decision) {

        if (decision == null) {
            throw new IllegalArgumentException(
                    "Route decision cannot be null");
        }

        PaymentProvider provider = decision.getSelectedProvider();

        String providerId = provider == null
                ? "NONE"
                : provider.getProviderId();

        System.out.println("========== ROUTING AUDIT ==========");
        System.out.println("Selected Provider: " + providerId);
        System.out.println("Risk Level: " + decision.getRiskLevel());
        System.out.println("Reason: " + decision.getReason());
        System.out.println("Applied Rules: " + decision.getAppliedRules());
        System.out.println("Fallback Used: " + decision.isFallbackUsed());
        System.out.println("===================================");
    }
}
