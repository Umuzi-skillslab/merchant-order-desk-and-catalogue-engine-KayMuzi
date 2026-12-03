
package execution;

import domain.Transaction;
import providers.PaymentProvider;
import routing.RouteDecision;

public class PaymentExecutionService {

    public PaymentExecutionResult execute(
            Transaction transaction,
            RouteDecision decision) {

        if (transaction == null) {
            throw new IllegalArgumentException(
                    "Transaction cannot be null."
            );
        }

        if (decision == null) {
            throw new IllegalArgumentException(
                    "Route decision cannot be null."
            );
        }

        PaymentProvider provider = decision.getSelectedProvider();

        // No provider was selected during routing.
        if (provider == null) {
            return new PaymentExecutionResult(
                    false,
                    null,
                    "Payment could not be processed because no provider was selected. "
                            + decision.getReason()
            );
        }

        // The provider may have become unavailable after routing.
        if (!provider.isAvailable()) {
            return new PaymentExecutionResult(
                    false,
                    provider.getProviderId(),
                    "Payment failed because "
                            + provider.getProviderId()
                            + " is unavailable."
            );
        }

        // Actually attempt to process the payment.
        boolean successful = provider.process(transaction);

        if (successful) {
            return new PaymentExecutionResult(
                    true,
                    provider.getProviderId(),
                    "Payment successfully processed by "
                            + provider.getProviderId() + "."
            );
        }

        return new PaymentExecutionResult(
                false,
                provider.getProviderId(),
                "Payment processing was declined by "
                        + provider.getProviderId() + "."
        );
    }
}
