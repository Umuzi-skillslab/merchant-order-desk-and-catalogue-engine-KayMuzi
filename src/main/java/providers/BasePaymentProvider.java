package providers;

import domain.Transaction;

public abstract class BasePaymentProvider implements PaymentProvider {

    private boolean available = true;
    private boolean processingSuccessful = true;

    @Override
    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public void setProcessingSuccessful(boolean processingSuccessful) {
        this.processingSuccessful = processingSuccessful;
    }

    protected boolean canProcess(Transaction transaction) {
        return transaction != null
                && isAvailable()
                && processingSuccessful;
    }

    @Override
    public abstract boolean process(Transaction transaction);
}
