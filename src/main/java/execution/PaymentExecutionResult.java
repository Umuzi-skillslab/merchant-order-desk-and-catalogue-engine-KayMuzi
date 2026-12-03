package execution;

public class PaymentExecutionResult {

    private final boolean successful;
    private final String providerId;
    private final String message;

    public PaymentExecutionResult(
            boolean successful,
            String providerId,
            String message) {

        this.successful = successful;
        this.providerId = providerId;
        this.message = message;
    }

    public boolean isSuccessful() {
        return successful;
    }

    public String getProviderId() {
        return providerId;
    }

    public String getMessage() {
        return message;
    }
}
