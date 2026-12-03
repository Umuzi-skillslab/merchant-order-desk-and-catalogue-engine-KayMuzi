
package execution;

import domain.Transaction;
import providers.ProviderA;
import providers.ProviderB;
import routing.RouteDecision;
import risk.RiskLevel;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PaymentExecutionServiceTest {

    private final PaymentExecutionService service =
            new PaymentExecutionService();

    private Transaction createTransaction() {
        return new Transaction(
                new BigDecimal("3000.00"),
                "CAPITEC",
                Instant.now()
        );
    }

    @Test
    void successfullyExecutesPaymentThroughSelectedProvider() {
        ProviderA provider = new ProviderA();

        RouteDecision decision = new RouteDecision(
                provider,
                "Provider A selected.",
                List.of("AMOUNT_ROUTING"),
                false,
                RiskLevel.LOW
        );

        PaymentExecutionResult result =
                service.execute(createTransaction(), decision);

        assertTrue(result.isSuccessful());
        assertEquals("PROVIDER_A", result.getProviderId());
        assertTrue(result.getMessage().contains("successfully"));
    }

    @Test
    void reportsFailureWhenProviderDeclinesPayment() {
        ProviderA provider = new ProviderA();
        provider.setProcessingSuccessful(false);

        RouteDecision decision = new RouteDecision(
                provider,
                "Provider A selected.",
                List.of("AMOUNT_ROUTING"),
                false,
                RiskLevel.LOW
        );

        PaymentExecutionResult result =
                service.execute(createTransaction(), decision);

        assertFalse(result.isSuccessful());
        assertEquals("PROVIDER_A", result.getProviderId());
        assertTrue(result.getMessage().contains("declined"));
    }

    @Test
    void reportsFailureWhenProviderBecomesUnavailable() {
        ProviderB provider = new ProviderB();
        provider.setAvailable(false);

        RouteDecision decision = new RouteDecision(
                provider,
                "Provider B selected.",
                List.of("AMOUNT_ROUTING"),
                false,
                RiskLevel.LOW
        );

        PaymentExecutionResult result =
                service.execute(createTransaction(), decision);

        assertFalse(result.isSuccessful());
        assertEquals("PROVIDER_B", result.getProviderId());
        assertTrue(result.getMessage().contains("unavailable"));
    }

    @Test
    void reportsFailureWhenNoProviderWasSelected() {
        RouteDecision decision = new RouteDecision(
                null,
                "Bank STANDARD_BANK is not supported.",
                List.of("BANK_SUPPORT"),
                false,
                RiskLevel.LOW
        );

        PaymentExecutionResult result =
                service.execute(createTransaction(), decision);

        assertFalse(result.isSuccessful());
        assertNull(result.getProviderId());
        assertTrue(result.getMessage().contains("not supported"));
    }

    @Test
    void rejectsNullTransaction() {
        ProviderA provider = new ProviderA();

        RouteDecision decision = new RouteDecision(
                provider,
                "Provider A selected.",
                List.of("AMOUNT_ROUTING"),
                false,
                RiskLevel.LOW
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.execute(null, decision)
        );
    }

    @Test
    void rejectsNullRouteDecision() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.execute(createTransaction(), null)
        );
    }
}
