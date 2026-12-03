
package providers;

import domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ProviderProcessingTest {

    private Transaction createTransaction() {
        return new Transaction(
                new BigDecimal("3000.00"),
                "CAPITEC",
                Instant.now()
        );
    }

    @Test
    void providerASuccessfullyProcessesAvailableTransaction() {
        ProviderA provider = new ProviderA();

        assertTrue(provider.process(createTransaction()));
    }

    @Test
    void providerAFailsWhenUnavailable() {
        ProviderA provider = new ProviderA();
        provider.setAvailable(false);

        assertFalse(provider.process(createTransaction()));
    }

    @Test
    void providerAFailsWhenProcessingIsDeclined() {
        ProviderA provider = new ProviderA();
        provider.setProcessingSuccessful(false);

        assertFalse(provider.process(createTransaction()));
    }

    @Test
    void providerBFailsWhenProcessingIsDeclined() {
        ProviderB provider = new ProviderB();
        provider.setProcessingSuccessful(false);

        assertFalse(provider.process(createTransaction()));
    }

    @Test
    void providerRejectsNullTransaction() {
        ProviderA provider = new ProviderA();

        assertFalse(provider.process(null));
    }
}
