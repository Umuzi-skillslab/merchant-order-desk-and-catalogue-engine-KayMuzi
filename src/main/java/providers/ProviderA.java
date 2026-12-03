package providers;

import domain.Transaction;

public class ProviderA extends BasePaymentProvider {

    @Override
    public String getProviderId() {
        return "PROVIDER_A";
    }

    @Override
    public boolean process(Transaction transaction) {
        return canProcess(transaction);
    }
}
