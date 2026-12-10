# Merchant Order Desk and Catalogue Engine

## Overview

The **Merchant Order Desk and Catalogue Engine** is a Java-based
commerce application developed for PayNest. It allows merchants to
create products, manage customers and orders, calculate order totals,
and process payments through a unified checkout flow.

The project was initially developed as part of **Capstone 1** and
extended in **Capstone 3: Unified Checkout Across Payment Rails**.

The Capstone 3 enhancement introduces polymorphic payment processing and
a configurable payment-routing demonstration. These additions
demonstrate how payment methods and payment providers can be managed
through separate responsibilities and reusable interfaces.

For a deeper explanation of the system architecture, routing flow, risk
policy, audit trail and design decisions, see [design.md](design.md).

------------------------------------------------------------------------

## Features

### Capstone 1 -- Merchant Order Desk

The original application supports:

-   Product creation and management.
-   Customer creation and management.
-   Order creation.
-   Adding products to orders.
-   Order item management.
-   Automatic order total calculation.
-   Console-based order summaries.

### Capstone 3 -- Unified Checkout Across Payment Rails

The application was extended with:

-   A `PaymentMethod` interface defining a common payment contract.
-   Polymorphic payment processing.
-   A `PaymentProcessor` responsible for processing payments.
-   Integration of payment processing into the order checkout flow.
-   Support for multiple payment methods.
-   Validation of zero and negative payment amounts.
-   Wallet balance validation to prevent payments exceeding the
    available balance.
-   Payment confirmation and order completion messages.
-   A dedicated receipt formatter to display successful order payments.

### Supported Payment Methods

Payment Method       Description
  -------------------- ------------------------------------------------------
Card Payment         Simulates payment using a bank card.
EFT Payment          Simulates payment through electronic funds transfer.
Wallet Payment       Simulates payment using an in-app wallet.
PayFlex Payment      Simulates payment using PayFlex.
PayJustNow Payment   Simulates payment using PayJustNow.

**Note:** Payments are simulated for demonstration purposes. No real
payment gateway integrations or financial transactions are performed.

------------------------------------------------------------------------

## Payment Routing Demonstration

The application includes a configurable payment-routing demonstration
that selects a payment provider based on transaction details and
configured routing rules.

### Routing Components

-   **`RoutingConfig`:** Holds routing settings, including provider bank
    support, the provider amount threshold, fallback provider, risk
    amount thresholds, risk scores, frequency thresholds, frequency
    window and risk-classification thresholds.
-   **`RoutingEngine`:** Defines the contract for routing a transaction.
-   **`DefaultRoutingEngine`:** Evaluates routing rules in priority
    order, calculates the transaction's risk level and creates a routing
    decision.
-   **`RoutingRule`:** Defines the contract for an individual routing
    rule.
-   **`BankSupportRule`:** Checks whether at least one configured
    provider supports the transaction's bank.
-   **`AmountRoutingRule`:** Selects the preferred provider based on the
    configured amount threshold and provider eligibility.
-   **`FallbackRule`:** Selects the configured fallback provider when
    the preferred provider cannot be used and the transaction is
    otherwise eligible.
-   **`PaymentProvider`:** Defines the contract for payment providers.
-   **`PaymentExecutionService`:** Attempts to execute the transaction
    through the provider selected by the routing engine.
-   **`PaymentExecutionResult`:** Represents the outcome of payment
    execution.
-   **`DecisionLogger`:** Records the routing decision, including the
    selected provider, risk level, reason, applied rules and fallback
    status.
-   **`RiskEvaluator` / `BasicRiskEvaluator`:** Calculate a risk score
    and classify the transaction as LOW, MEDIUM or HIGH.

### Configured Routing Policy

The demonstration uses the following configuration:

Setting                                              Configuration
  ---------------------------------------------------- ---------------
Provider A supported banks                           FNB, CAPITEC
Provider B supported banks                           ABSA, CAPITEC
Provider A maximum routing amount                    R5,000.00
Primary provider for amounts at or below R5,000.00   PROVIDER_A
Primary provider for amounts above R5,000.00         PROVIDER_B
Configured fallback provider                         PROVIDER_A

The routing engine evaluates all rules according to their configured priorities, using ascending numeric order (lower numbers are evaluated first). When two or more rules share the same priority, alphabetical rule ID determines the evaluation order.

In the demonstration configuration, the bank-support rule has priority 1, the amount-routing rule has priority 2, and the fallback rule has priority 3. Therefore, bank support is checked before amount-based provider selection, while fallback is evaluated later according to its configured priority.

The fallback rule only selects a provider when the transaction is eligible and the preferred provider cannot be used. A bank unsupported by both providers is rejected rather than sent to fallback.

### Demonstrated Routing Scenarios

  -----------------------------------------------------------------------
Scenario                Transaction             Expected outcome
  ----------------------- ----------------------- -----------------------
Primary routing         CAPITEC, R3,000.00      PROVIDER_A is selected.

Fallback routing        CAPITEC, R7,000.00,     PROVIDER_A is selected
with PROVIDER_B         through fallback.
unavailable

Unsupported bank        STANDARD_BANK,          No provider is selected
R1,000.00               and execution does not
proceed.
  -----------------------------------------------------------------------

These scenarios demonstrate primary provider selection, fallback
behaviour and rejection when no configured provider supports the
transaction's bank.

### Routing Audit and Traceability

Each routing decision produces an audit trace containing:

-   Selected provider, or `NONE` when no provider qualifies.
-   Risk classification.
-   Reason for the routing decision.
-   Applied routing rules.
-   Whether fallback routing was used.

This provides visibility into how the system reached a routing decision
and supports troubleshooting and traceability.

**Important:** Selecting a provider and executing a payment are separate
stages. The routing engine determines the provider, while the payment
execution service attempts to process the transaction through that
provider. A routing decision alone does not mean that payment execution
succeeded.

------------------------------------------------------------------------

## Risk Assessment and Handling

PayNest evaluates each transaction using amount-based and
transaction-frequency indicators. The risk policy is held centrally in
`RoutingConfig` and supplied to `BasicRiskEvaluator` through constructor
injection. This keeps policy values separate from the evaluation logic
and makes them easier to adjust.

### Amount-Based Risk Scoring

Transaction amount                   Risk score
  ---------------------------------- ------------
R5,000.00 or below                            0
Above R5,000.00 up to R15,000.00              1
Above R15,000.00                              2

### Transaction-Frequency Risk Scoring

The evaluator examines previous transactions from the same bank within a
configurable five-minute window. The current transaction is included in
the count.

Transactions within five minutes     Risk score
  ---------------------------------- ------------
1--2 transactions                             0
3--4 transactions                             2
5 or more transactions                        3

Transactions from different banks are assessed separately. Historical
transactions outside the configured time window, or later than the
current transaction timestamp, are not included.

### Risk Classification

The amount-based and frequency-based scores are added together to
determine the final risk level.

Combined risk score   Risk classification
  --------------------- ---------------------
0--1                  LOW
2--3                  MEDIUM
4 or higher           HIGH

For example:

-   A transaction of R8,000.00 with no transaction history receives a
    score of 1 and is classified as LOW.
-   A transaction of R20,000.00 with no transaction history receives a
    score of 2 and is classified as MEDIUM.
-   Three transactions involving the same bank within five minutes
    receive a frequency score of 2 and are classified as MEDIUM if there
    are no additional risk points.
-   Five transactions involving the same bank within five minutes
    receive a frequency score of 3. Combined with a R20,000.00
    transaction, the total score is 5 and the classification is HIGH.

The current configured policy uses these values:

Risk setting                             Configured value
  -------------------------------------- ------------------
Medium amount threshold                         R5,000.00
High amount threshold                          R15,000.00
Medium amount score                                     1
High amount score                                       2
Medium frequency count                     3 transactions
High frequency count                       5 transactions
Medium frequency score                                  2
High frequency score                                    3
Frequency window                                5 minutes
Medium risk classification threshold             2 points
High risk classification threshold               4 points

**Risk-handling approach:** In the current implementation, LOW, MEDIUM
and HIGH risk levels are recorded for monitoring and traceability. The
risk classification does not independently block payment execution.

The frequency assessment currently uses the bank identifier as its
grouping criterion because the transaction model does not include a
customer or account identifier. This is a limitation of the
demonstration model.

------------------------------------------------------------------------

## Technologies Used

Technology                           Purpose
  ------------------------------------ -----------------------------------------
Java 21                              Application development
Apache Maven                         Project management and build automation
JUnit Jupiter 5.13.4                 Unit testing
Maven Exec Plugin 3.3.0              Running the Java application
Maven Surefire Plugin 3.5.2          Running and reporting automated tests
Visual Studio Code / IntelliJ IDEA   Development environments

------------------------------------------------------------------------

## Requirements and Prerequisites

Before running the application, ensure that you have:

-   Java Development Kit (JDK) 21 or later.
-   Apache Maven.
-   Visual Studio Code or IntelliJ IDEA.
-   Extension Pack for Java in Visual Studio Code (recommended).

Verify your Java installation:

``` bash
java -version
```

Verify your Maven installation:

``` bash
mvn -version
```

------------------------------------------------------------------------

## Getting Started

### 1. Clone the Repository

Open a terminal and navigate to the directory where you want to store
the project.

Clone the GitHub repository:

``` bash
git clone https://github.com/Umuzi-skillslab/merchant-order-desk-and-catalogue-engine-KayMuzi.git
```

Navigate into the project directory:

``` bash
cd merchant-order-desk-and-catalogue-engine-KayMuzi
```

### 2. Open the Project

Open the project folder in Visual Studio Code or your preferred IDE.

Ensure that you open the main project directory containing the `pom.xml`
file.

### 3. Compile the Application

Run:

``` bash
mvn compile
```

This compiles the Java source files and checks for compilation errors.

### 4. Run the Application

Execute:

``` bash
mvn exec:java
```

The configured main class is:

``` java
app.Paynest
```

The application demonstrates two workflows:

1.  Merchant checkout, payment processing and receipt generation.
2.  Payment routing, provider selection, risk assessment, fallback
    handling and execution results.

### 5. Run the Unit Tests

Execute:

``` bash
mvn clean test
```

Maven runs the project's JUnit tests and reports the results in the
terminal.

### 6. Build the Packaged Application

To run the tests and package the application into a JAR, execute:

``` bash
mvn clean package
```

The packaged JAR is generated under:

``` text
target/merchant-order-desk-1.0-SNAPSHOT.jar
```

------------------------------------------------------------------------

## Unified Checkout Implementation

### PaymentMethod Interface

A common `PaymentMethod` interface defines the contract that all payment
implementations must follow.

``` java
public interface PaymentMethod {

    boolean processPayment(double amount);

    String getPaymentType();
}
```

Every payment implementation provides these methods:

-   `processPayment(double amount)` handles payment processing and
    returns a success or failure result.
-   `getPaymentType()` returns the payment method's identifying label.

### Payment Processing

The `PaymentProcessor` accepts the `PaymentMethod` interface rather than
depending on a specific payment implementation.

This allows the same checkout process to work with different payment
methods.

### Checkout Demonstration

The application demonstrates polymorphism through the following pattern
in `Paynest.java`:

``` java
PaymentMethod paymentMethod = new CardPayment();

boolean paymentSuccessful = order.checkout(paymentMethod);
```

The selected payment method can be changed without changing the checkout
call. For example:

``` java
PaymentMethod paymentMethod = new EftPayment();
// or
PaymentMethod paymentMethod = new WalletPayment();
```

The checkout call remains the same:

``` java
order.checkout(paymentMethod);
```

This demonstrates how different payment implementations can be used
through a single interface.

### Receipt Formatting

The `ReceiptFormatter` class is located in the shared `helpers` package.
It is responsible for displaying the customer receipt after a successful
checkout.

The receipt includes:

-   Order number.
-   Customer details.
-   Purchased items and quantities.
-   Individual item subtotals.
-   Order total.
-   Payment method.
-   Payment status.

Receipt formatting is kept separate from payment processing and order
management. This makes the receipt presentation easier to maintain
without placing additional formatting responsibilities inside the
`Order` or `PaymentProcessor` classes.

------------------------------------------------------------------------

## Why Interfaces and Polymorphism Were Used

Interfaces were used to create a flexible and maintainable payment
processing system.

Instead of implementing separate checkout logic for card, EFT, wallet
and other payment methods, the application uses a common `PaymentMethod`
interface.

This provides several benefits:

-   **Abstraction:** The checkout process depends on a common payment
    contract rather than individual payment classes.
-   **Polymorphism:** Different payment methods can be processed using
    the same checkout functionality.
-   **Extensibility:** New payment methods can be introduced without
    modifying the existing order calculation logic.
-   **Maintainability:** Payment-specific behaviour is handled within
    individual payment classes.
-   **Reduced code duplication:** The application uses one unified
    checkout process instead of separate payment flows.

------------------------------------------------------------------------

## Design Decision: Monetary Values

For the merchant order and checkout portion of this coursework, `double`
was chosen to represent monetary values and perform order total
calculations, keeping the implementation straightforward for the scope
of the assignment.

For production financial applications, `BigDecimal` would generally be
preferred because it provides precise decimal arithmetic and greater
control over monetary calculations.

The payment-routing demonstration uses `BigDecimal` for transaction
amounts.

------------------------------------------------------------------------

## Expected Application Output

Running mvn exec:java produces the following output:
````
======================================
PAYNEST MERCHANT CHECKOUT
======================================
Processing card payment for R13000.00
Payment successful via CARD
Amount: R13000.00
Order 1001 completed successfully.
======================================
PAYNEST RECEIPT
======================================
Order Number: 1001
Customer: Kayleigh Pepper
Email: kayleigh@gmail.com
--------------------------------------
ITEMS
Laptop x 1 - R12000.00
Wireless Keyboard x 2 - R1000.00
--------------------------------------
TOTAL: R13000.00
Payment Method: CARD
Payment Status: SUCCESSFUL
======================================
Thank you for shopping!
======================================
======================================
PAYNEST PAYMENT ROUTING SYSTEM
======================================
--- SCENARIO 1: PRIMARY ROUTING ---
========== ROUTING AUDIT ==========
Selected Provider: PROVIDER_A
Risk Level: LOW
Reason: Bank CAPITEC is supported. Rule AMOUNT_ROUTING selected PROVIDER_A based on the transaction policy.
Applied Rules: [BANK_SUPPORT, AMOUNT_ROUTING]
Fallback Used: false
===================================
--- PAYMENT EXECUTION RESULT ---
Provider: PROVIDER_A
Successful: true
Message: Payment successfully processed by PROVIDER_A.
--------------------------------
--- SCENARIO 2: FALLBACK ROUTING ---
========== ROUTING AUDIT ==========
Selected Provider: PROVIDER_A
Risk Level: LOW
Reason: Bank CAPITEC is supported. PROVIDER_B is unavailable. Primary routing failed. Fallback activated because no primary provider qualified. PROVIDER_A was selected.
Applied Rules: [BANK_SUPPORT, AMOUNT_ROUTING, FALLBACK]
Fallback Used: true
===================================
--- PAYMENT EXECUTION RESULT ---
Provider: PROVIDER_A
Successful: true
Message: Payment successfully processed by PROVIDER_A.
--------------------------------
--- SCENARIO 3: UNSUPPORTED BANK ---
========== ROUTING AUDIT ==========
Selected Provider: NONE
Risk Level: LOW
Reason: Bank STANDARD_BANK is not supported by either payment provider.
Applied Rules: [BANK_SUPPORT]
Fallback Used: false
===================================
--- PAYMENT EXECUTION RESULT ---
Provider: NONE
Successful: false
Message: Payment could not be processed because no provider was selected. Bank STANDARD_BANK is not supported by either payment provider.
 ````

                              
After successful checkout, the receipt displays the order number,
customer details, purchased items, total, payment method and payment
status. The exact console output depends on the payment method selected
in `Paynest.java`.

The routing demonstration then displays the routing audit and payment
execution result for its configured scenarios.

------------------------------------------------------------------------

## Testing

The application includes unit tests written using JUnit 5.

### Test Coverage

The test suite covers:

-   Domain object creation, order calculations and order item
    validation.
-   Payment method processing and polymorphic checkout.
-   Correct payment amounts passed through checkout.
-   Rejection of zero and negative payment amounts.
-   Wallet balance validation and insufficient-funds handling.
-   Checkout failure when a payment method is missing or payment is
    declined.
-   Provider processing and provider eligibility.
-   Amount-based routing, bank support and fallback behaviour.
-   Risk scoring based on transaction amount and frequency.
-   Routing decisions, risk classifications and audit output.

### Running the Tests

Execute:

``` bash
mvn clean test
```

Maven Surefire reports are generated under:

``` text
target/surefire-reports/
```

**Latest verified result (10 December 2026):** `mvn clean test` completed
successfully with 58 tests, 0 failures, 0 errors and 0 skipped tests.
`mvn clean package` also completed successfully and generated the
project JAR. Run the commands again after making changes to verify the
current state of the project.

------------------------------------------------------------------------

## Project Structure

The project follows a standard Maven directory structure. The main
source packages are organised by responsibility:

``` text
|   .gitignore
|   design.md
|   pom.xml
|   README.md
|   
---src
|   ---main
|   |   ---java
|   |       ---app
|   |       |       Paynest.java
|   |       |       
|   |       ---config
|   |       |       RoutingConfig.java
|   |       |       
|   |       ---domain
|   |       |       Customer.java
|   |       |       Order.java
|   |       |       OrderItem.java
|   |       |       Product.java
|   |       |       Transaction.java
|   |       |       
|   |       +---execution
|   |       |       PaymentExecutionResult.java
|   |       |       PaymentExecutionService.java
|   |       |       
|   |       +---helpers
|   |       |       ReceiptFormatter.java
|   |       |       
|   |       +---payment
|   |       |       CardPayment.java
|   |       |       EftPayment.java
|   |       |       PayFlexPayment.java
|   |       |       PayJustNowPayment.java
|   |       |       PaymentMethod.java
|   |       |       PaymentProcessor.java
|   |       |       WalletPayment.java
|   |       |       
|   |       ---providers
|   |       |       BasePaymentProvider.java
|   |       |       PaymentProvider.java
|   |       |       ProviderA.java
|   |       |       ProviderB.java
|   |       |       
|   |       ---risk
|   |       |       BasicRiskEvaluator.java
|   |       |       RiskEvaluator.java
|   |       |       RiskLevel.java
|   |       |       
|   |       ---routing
|   |       |       DecisionLogger.java
|   |       |       DefaultRoutingEngine.java
|   |       |       RouteDecision.java
|   |       |       RoutingEngine.java
|   |       |       
|   |       ---rules
|   |       |       AbstractRoutingRule.java
|   |       |       AmountRoutingRule.java
|   |       |       BankSupportRule.java
|   |       |       FallbackRule.java
|   |       |       RoutingRule.java
|   |       |       
|   |       \---service
|   |               OrderService.java
|   |               
|   \---test
|       \---java
|           ---domain
|           |       OrderItemTest.java
|           |       OrderItemValidationTest.java
|           |       OrderTest.java
|           |       
|           ---execution
|           |       PaymentExecutionServiceTest.java
|           |       
|           ---payment
|           |       AdditionalPaymentMethodsTest.java
|           |       CheckoutAmountTest.java
|           |       OrderCheckoutTest.java
|           |       PaymentMethodTest.java
|           |       WalletPaymentTest.java
|           |       
|           ---providers
|           |       ProviderProcessingTest.java
|           |       
|           ---risk
|           |       BasicRiskEvaluatorTest.java
|           |       
|           ---routing
|           |       DefaultRoutingEngineTest.java
|           |       RoutingTestFixtures.java
|           |       
|           ---rules
|                   AmountRoutingRuleTest.java
|                   BankSupportRuleTest.java
|                   FallbackRuleTest.java
|                   

```

The test directory contains the JUnit test classes corresponding to the
application components. 

------------------------------------------------------------------------

## Maven Configuration

The project uses Maven for dependency management, compilation, test
execution and packaging.

The `pom.xml` file defines:

-   Project group ID: `Kayleigh`
-   Artifact ID: `merchant-order-desk`
-   Project version: `1.0-SNAPSHOT`
-   Java compiler release: `21`
-   JUnit Jupiter version: `5.13.4`
-   Maven Exec Plugin version: `3.3.0`
-   Maven Surefire Plugin version: `3.5.2`
-   Main application class: `app.Paynest`

------------------------------------------------------------------------

## Further Design Documentation

See [design.md](design.md) for the detailed technical design, including:

-   Component responsibilities and interactions.
-   Routing rule priorities and provider selection.
-   Centralised risk-policy configuration.
-   Routing decision traces and audit logging.
-   Design trade-offs, limitations and possible future improvements.

------------------------------------------------------------------------

## Conclusion

The Merchant Order Desk and Catalogue Engine demonstrates the
application of object-oriented programming principles in a practical
Java commerce application.

Capstone 1 established the core order management functionality, while
Capstone 3 extended the application with unified checkout across
multiple payment methods.

The project also demonstrates configurable payment routing, provider
selection, fallback handling, risk classification and routing audit
information.

By applying interfaces, polymorphism, centralised configuration and
separation of responsibilities, PayNest provides a flexible structure
that can be extended with additional payment methods and routing
capabilities.
