package providers;

import domain.Transaction;

public interface PaymentProvider {

    String getProviderId();

    boolean process(Transaction transaction);

    boolean isAvailable();
}