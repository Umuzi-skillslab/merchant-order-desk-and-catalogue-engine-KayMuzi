package providers;

import domain.Transaction;

public class ProviderB extends BasePaymentProvider {

    @Override
    public String getProviderId() {
        return "PROVIDER_B";
    }

    @Override
    public boolean process(Transaction transaction) {
        return canProcess(transaction);
    }
}