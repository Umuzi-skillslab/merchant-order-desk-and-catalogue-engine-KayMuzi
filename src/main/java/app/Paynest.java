package app;

import config.RoutingConfig;
import domain.Customer;
import domain.Order;
import domain.Product;
import domain.Transaction;

import execution.PaymentExecutionResult;
import execution.PaymentExecutionService;

import payment.CardPayment;
import providers.PaymentProvider;
import providers.ProviderA;
import providers.ProviderB;

import routing.DefaultRoutingEngine;
import routing.RouteDecision;

import rules.AmountRoutingRule;
import rules.BankSupportRule;
import rules.FallbackRule;
import rules.RoutingRule;

import service.OrderService;

import payment.EftPayment;
import payment.PaymentMethod;

import helpers.ReceiptFormatter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.time.Duration;

public class Paynest {

    public static void main(String[] args) {

        // Demonstration 1: Existing merchant order and checkout.
        demonstrateOrderCheckout();

        // Demonstration 2: Payment routing and execution.
        demonstratePaymentRouting();
    }

    private static void demonstrateOrderCheckout() {

        System.out.println("\n======================================");
        System.out.println("      PAYNEST MERCHANT CHECKOUT");
        System.out.println("======================================");

        Product laptop = new Product(1, "Laptop", 12000);
        Product keyboard = new Product(2, "Wireless Keyboard", 500);

        Customer customer = new Customer(
                1,
                "Kayleigh Pepper",
                "kayleigh@gmail.com"
        );

        OrderService orderService = new OrderService();

        Order order = orderService.createOrder(1001, customer);

        orderService.addItem(order, laptop, 1);
        orderService.addItem(order, keyboard, 2);

        PaymentMethod paymentMethod = new CardPayment();

        boolean paymentSuccessful = order.checkout(paymentMethod);

        if (paymentSuccessful) {
            ReceiptFormatter.printReceipt(order, paymentMethod);
        } else {
            System.out.println("A receipt cannot be generated because payment failed.");
        }
    }

    private static void demonstratePaymentRouting() {

        System.out.println("\n======================================");
        System.out.println("   PAYNEST PAYMENT ROUTING SYSTEM");
        System.out.println("======================================");

        // STEP 1: Configure the routing policy.

        RoutingConfig config = new RoutingConfig(
                // Existing routing configuration
                new BigDecimal("5000.00"),
                Set.of("FNB", "CAPITEC"),
                Set.of("ABSA", "CAPITEC"),
                "PROVIDER_A",
                "PROVIDER_B",
                "PROVIDER_A",

                // Risk amount thresholds
                new BigDecimal("5000.00"),
                new BigDecimal("15000.00"),

                // Risk scoring values
                1,
                2,
                2,
                3,

                // Transaction frequency thresholds
                3,
                5,
                Duration.ofMinutes(5),

                // Overall risk classification thresholds
                2,
                4
        );
        // STEP 2: Create payment providers.

        ProviderA providerA = new ProviderA();
        ProviderB providerB = new ProviderB();

        List<PaymentProvider> providers =
                List.of(providerA, providerB);

        // STEP 3: Define routing rules.

        List<RoutingRule> rules = List.of(
                new BankSupportRule(config, 1),
                new AmountRoutingRule(config, 2),
                new FallbackRule(config, 3)
        );

        // STEP 4: Create the routing engine and execution service.

        DefaultRoutingEngine routingEngine =
                new DefaultRoutingEngine(rules, providers, config);

        PaymentExecutionService executionService =
                new PaymentExecutionService();

        // SCENARIO 1: Successful primary routing.

        System.out.println("\n--- SCENARIO 1: PRIMARY ROUTING ---");

        Transaction transactionOne = new Transaction(
                new BigDecimal("3000.00"),
                "CAPITEC",
                Instant.now()
        );

        processTransaction(
                transactionOne,
                routingEngine,
                executionService
        );

        // SCENARIO 2: Provider B unavailable, fallback activated.

        System.out.println("\n--- SCENARIO 2: FALLBACK ROUTING ---");

        providerB.setAvailable(false);

        Transaction transactionTwo = new Transaction(
                new BigDecimal("7000.00"),
                "CAPITEC",
                Instant.now()
        );

        processTransaction(
                transactionTwo,
                routingEngine,
                executionService
        );
        // SCENARIO 3: Bank is unsupported by both providers.

        System.out.println("\n--- SCENARIO 3: UNSUPPORTED BANK ---");

        Transaction transactionThree = new Transaction(
                new BigDecimal("1000.00"),
                "STANDARD_BANK",
                Instant.now()
        );

        processTransaction(
                transactionThree,
                routingEngine,
                executionService
        );
    }

    private static void processTransaction(
            Transaction transaction,
            DefaultRoutingEngine routingEngine,
            PaymentExecutionService executionService) {

        // First, obtain a routing decision.
        RouteDecision decision = routingEngine.route(transaction);

        // Then execute the payment through the selected provider.
        PaymentExecutionResult result =
                executionService.execute(transaction, decision);

        // Display the execution outcome.
        System.out.println("\n--- PAYMENT EXECUTION RESULT ---");

        System.out.println(
                "Provider: "
                        + (result.getProviderId() == null
                        ? "NONE"
                        : result.getProviderId())
        );

        System.out.println(
                "Successful: " + result.isSuccessful()
        );

        System.out.println(
                "Message: " + result.getMessage()
        );

        System.out.println("--------------------------------");
    }
}
