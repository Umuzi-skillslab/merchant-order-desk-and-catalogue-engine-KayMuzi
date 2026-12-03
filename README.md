# Merchant Order Desk and Catalogue Engine

## Overview

The **Merchant Order Desk and Catalogue Engine** is a Java-based commerce application developed for PayNest. It allows merchants to create products, manage customers and orders, calculate order totals, and process payments through a unified checkout flow.

The project was initially developed as part of **Capstone 1** and extended in **Capstone 3: Unified Checkout Across Payment Rails**.

The Capstone 3 enhancement introduces polymorphic payment processing and a configurable payment-routing demonstration. These additions demonstrate how payment methods and payment providers can be managed through separate responsibilities and reusable interfaces.

---

## Features

### Capstone 1 – Merchant Order Desk

The original application supports:

- Product creation and management.
- Customer creation and management.
- Order creation.
- Adding products to orders.
- Order item management.
- Automatic order total calculation.
- Console-based order summaries.

### Capstone 3 – Unified Checkout Across Payment Rails

The application was extended with:

- A `PaymentMethod` interface defining a common payment contract.
- Polymorphic payment processing.
- A `PaymentProcessor` responsible for processing payments.
- Integration of payment processing into the order checkout flow.
- Support for multiple payment methods.
- Validation of zero and negative payment amounts.
- Wallet balance validation to prevent payments exceeding the available balance.
- Payment confirmation and order completion messages.
- A dedicated receipt formatter to display successful order payments.

### Supported Payment Methods

| Payment Method | Description |
|---|---|
| Card Payment | Simulates payment using a bank card. |
| EFT Payment | Simulates payment through electronic funds transfer. |
| Wallet Payment | Simulates payment using an in-app wallet. |
| PayFlex Payment | Simulates payment using PayFlex. |
| PayJustNow Payment | Simulates payment using PayJustNow. |

**Note:** Payments are simulated for demonstration purposes. No real payment gateway integrations or financial transactions are performed.

---

## Payment Routing Demonstration

The application includes a configurable payment-routing demonstration that selects a payment provider based on transaction details and configured routing rules.

### Routing Components

- **RoutingConfig:** Holds routing configuration, including provider bank support, amount thresholds and fallback provider settings.
- **RoutingEngine:** Evaluates routing rules and determines which provider should handle a transaction.
- **RoutingRule:** Defines the contract for individual routing rules.
- **BankSupportRule:** Checks whether a transaction's bank is supported by the configured providers.
- **AmountRoutingRule:** Selects a preferred provider based on the configured transaction amount threshold and provider eligibility.
- **FallbackRule:** Provides an alternative provider when the primary routing process cannot select an eligible provider.
- **PaymentProvider:** Defines the contract for payment providers.
- **PaymentExecutionService:** Executes a transaction through the provider selected by the routing engine.
- **PaymentExecutionResult:** Represents the outcome of payment execution.
- **DecisionLogger:** Records routing decisions for audit and traceability.

### Configured Routing Policy

The demonstration uses the following configuration:

| Setting | Configuration |
|---|---|
| Provider A supported banks | FNB, CAPITEC |
| Provider B supported banks | ABSA, CAPITEC |
| Provider A amount threshold | R5,000.00 |
| Primary provider for lower amounts | PROVIDER_A |
| Primary provider for higher amounts | PROVIDER_B |
| Configured fallback provider | PROVIDER_A |

The routing engine evaluates bank support and amount-based routing before applying the fallback rule when necessary.

### Demonstrated Routing Scenarios

The application demonstrates three routing outcomes:

| Scenario | Transaction | Expected outcome |
|---|---|---|
| Primary routing | CAPITEC, R3,000.00 | Provider A is selected. |
| Fallback routing | CAPITEC, R7,000.00, with Provider B unavailable | Provider A is selected through fallback. |
| Unsupported bank | STANDARD_BANK, R1,000.00 | No provider is selected and execution fails. |

These scenarios demonstrate primary provider selection, fallback behaviour and rejection when no configured provider supports the transaction's bank.

### Routing Audit and Traceability

Each routing decision produces an audit record containing:

- Selected provider.
- Risk classification.
- Reason for the routing decision.
- Applied routing rules.
- Whether fallback routing was used.

This provides visibility into how the system reached a routing decision and supports troubleshooting and traceability.

**Important:** Selecting a provider and executing a payment are separate stages. The routing engine determines the provider, while the payment execution service attempts to process the transaction through that provider.

---

## Risk Assessment and Handling

PayNest evaluates each transaction before making a payment-routing decision. The risk assessment considers transaction amount and transaction frequency within a five-minute time window.

Transactions are assigned a risk score based on the following indicators:

| Risk indicator | Condition | Risk score |
|---|---|---:|
| Medium transaction amount | Amount exceeds R5,000 | 1 |
| High transaction amount | Amount exceeds R15,000 | 2 |
| Medium transaction frequency | At least 3 transactions involving the same bank within 5 minutes, including the current transaction | 2 |
| High transaction frequency | At least 5 transactions involving the same bank within 5 minutes, including the current transaction | 3 |

The combined risk score determines the risk classification:

| Risk score | Risk level |
|---|---|
| 0–1 | LOW |
| 2–3 | MEDIUM |
| 4 or higher | HIGH |

The risk classification is included in the routing decision and recorded by the routing audit logger.

**Risk-handling approach:** In the current implementation, LOW, MEDIUM and HIGH risk levels are recorded for monitoring and traceability. The risk classification does not independently block payment execution.

The frequency assessment currently uses the bank identifier as its grouping criterion because the transaction model does not include a customer or account identifier. This is a limitation of the demonstration model.

---

## Technologies Used

| Technology | Purpose |
|---|---|
| Java 21 | Application development |
| Apache Maven | Project management and build automation |
| JUnit Jupiter 5.13.4 | Unit testing |
| Maven Exec Plugin 3.3.0 | Running the Java application |
| Visual Studio Code / IntelliJ IDEA | Development environments |

---

## Requirements and Prerequisites

Before running the application, ensure that you have:

- Java Development Kit (JDK) 21 or later.
- Apache Maven.
- Visual Studio Code or IntelliJ IDEA.
- Extension Pack for Java in Visual Studio Code (recommended).

Verify your Java installation:

```bash
java -version
```

Verify your Maven installation:

```bash
mvn -version
```

---

## Getting Started

### 1. Clone the Repository

Open a terminal and navigate to the directory where you want to store the project.

Clone the GitHub repository:

```bash
git clone https://github.com/Umuzi-skillslab/merchant-order-desk-and-catalogue-engine-KayMuzi.git
```

Navigate into the project directory:

```bash
cd merchant-order-desk-and-catalogue-engine-KayMuzi
```

### 2. Open the Project

Open the project folder in Visual Studio Code or your preferred IDE.

Ensure that you open the main project directory containing the `pom.xml` file.

### 3. Compile the Application

Run:

```bash
mvn compile
```

This compiles the Java source files and checks for compilation errors.

### 4. Run the Application

Execute:

```bash
mvn exec:java
```

The configured main class is:

```java
app.Paynest
```

The application demonstrates two separate workflows:

1. Merchant checkout, payment processing and receipt generation.
2. Payment routing, provider selection, fallback handling and execution results.

### 5. Run the Unit Tests

Execute:

```bash
mvn clean test
```

Maven runs the project's JUnit tests and reports the results in the terminal.

---

## Unified Checkout Implementation

### PaymentMethod Interface

A common `PaymentMethod` interface defines the contract that all payment implementations must follow.

```java
public interface PaymentMethod {

    boolean processPayment(double amount);

    String getPaymentType();
}
```

Every payment implementation provides these methods:

- `processPayment(double amount)` handles payment processing and returns a success or failure result.
- `getPaymentType()` returns the payment method's identifying label.

### Payment Processing

The `PaymentProcessor` accepts the `PaymentMethod` interface rather than depending on a specific payment implementation.

This allows the same checkout process to work with different payment methods.

### Checkout Demonstration

The application demonstrates polymorphism through the following implementation in `Paynest.java`:

```java
PaymentMethod paymentMethod = new CardPayment();

boolean paymentSuccessful = order.checkout(paymentMethod);
```

The selected payment method can be changed without changing the checkout call.

For example:

```java
PaymentMethod paymentMethod = new EftPayment();
```

Or:

```java
PaymentMethod paymentMethod = new WalletPayment();
```

The checkout call remains unchanged:

```java
order.checkout(paymentMethod);
```

This demonstrates how different payment implementations can be used through a single interface.

### Receipt Formatting

The `ReceiptFormatter` class is located in the shared `helpers` package.

It is responsible for displaying the customer receipt after a successful checkout.

The receipt includes:

- Order number.
- Customer details.
- Purchased items and quantities.
- Individual item subtotals.
- Order total.
- Payment method.
- Payment status.

Receipt formatting is kept separate from payment processing and order management. This makes the receipt presentation easier to maintain without placing additional formatting responsibilities inside the `Order` or `PaymentProcessor` classes.

---

## Why Interfaces and Polymorphism Were Used

Interfaces were used to create a flexible and maintainable payment processing system.

Instead of implementing separate checkout logic for card, EFT, wallet and other payment methods, the application uses a common `PaymentMethod` interface.

This provides several benefits:

- **Abstraction:** The checkout process depends on a common payment contract rather than individual payment classes.
- **Polymorphism:** Different payment methods can be processed using the same checkout functionality.
- **Extensibility:** New payment methods can be introduced without modifying the existing order calculation logic.
- **Maintainability:** Payment-specific behaviour is handled within individual payment classes.
- **Reduced code duplication:** The application uses one unified checkout process instead of separate payment flows.

---

## Design Decision: Monetary Values

For this project, `double` was chosen to represent monetary values and perform order total calculations, keeping the implementation straightforward for the scope of the coursework.

For production financial applications, `BigDecimal` would generally be preferred because it provides more precise decimal arithmetic and greater control over monetary calculations.

The payment-routing demonstration uses `BigDecimal` for transaction amounts.

---

## Expected Application Output

The current merchant checkout demonstration uses Card payment and generates a receipt after successful payment.

The order contains:

| Product | Quantity | Unit price | Subtotal |
|---|---:|---:|---:|
| Laptop | 1 | R12,000.00 | R12,000.00 |
| Wireless Keyboard | 2 | R500.00 | R1,000.00 |
| **Total** | | | **R13,000.00** |

The expected receipt output includes:

```text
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
```

The routing demonstration then displays the routing audit and payment execution result for each of its three scenarios.

---

## Testing

The application includes unit tests written using JUnit 5.

### Domain Tests

The following tests cover the order domain:

- `OrderTest`
- `OrderItemTest`
- `OrderItemValidationTest`

These tests verify order creation, calculations, order item functionality and validation.

### Payment Tests

The following tests cover payment processing and checkout:

- `PaymentMethodTest`
- `CheckoutAmountTest`
- `OrderCheckoutTest`
- `AdditionalPaymentMethodsTest`
- `WalletPaymentTest`

These tests verify:

- Payment method functionality.
- Payment processing.
- Correct payment amounts during checkout.
- Checkout integration.
- Polymorphic payment behaviour.
- Rejection of invalid payment amounts.
- Wallet balance validation and insufficient-funds handling.
- Checkout failure when a payment method is missing or payment is declined.

### Running the Tests

Execute:

```bash
mvn clean test
```

The Maven Surefire reports are generated under:

```text
target/surefire-reports/
```

The final test count and results should be updated in this README after the final test run.

---

## Project Structure

The project follows a standard Maven directory structure.

```text
src/main/java/
├── app/
│   └── Paynest.java
├── config/
│   └── RoutingConfig.java
├── domain/
│   ├── Customer.java
│   ├── Order.java
│   ├── OrderItem.java
│   ├── Product.java
│   └── Transaction.java
├── execution/
│   ├── PaymentExecutionResult.java
│   └── PaymentExecutionService.java
├── helpers/
│   └── ReceiptFormatter.java
├── payment/
│   ├── PaymentMethod.java
│   ├── PaymentProcessor.java
│   ├── CardPayment.java
│   ├── EftPayment.java
│   ├── WalletPayment.java
│   ├── PayFlexPayment.java
│   └── PayJustNowPayment.java
├── providers/
│   ├── PaymentProvider.java
│   ├── BasePaymentProvider.java
│   ├── ProviderA.java
│   └── ProviderB.java
├── risk/
│   ├── RiskEvaluator.java
│   ├── RiskLevel.java
│   └── BasicRiskEvaluator.java
├── routing/
│   ├── RoutingEngine.java
│   ├── DefaultRoutingEngine.java
│   ├── RouteDecision.java
│   ├── DecisionLogger.java
│   └── RoutingTestFixtures.java
├── rules/
│   ├── RoutingRule.java
│   ├── AbstractRoutingRule.java
│   ├── BankSupportRule.java
│   ├── AmountRoutingRule.java
│   └── FallbackRule.java
└── service/
    └── OrderService.java
```

---

## Maven Configuration

The project uses Maven for dependency management, compilation and test execution.

The `pom.xml` file defines:

- Project group ID: `Kayleigh`
- Artifact ID: `merchant-order-desk`
- Project version: `1.0-SNAPSHOT`
- Java compiler release: `21`
- JUnit Jupiter version: `5.13.4`
- Maven Exec Plugin version: `3.3.0`
- Main application class: `app.Paynest`
- Maven Surefire Plugin version: `3.5.2`

---

## Conclusion

The Merchant Order Desk and Catalogue Engine demonstrates the application of object-oriented programming principles in a practical Java commerce application.

Capstone 1 established the core order management functionality, while Capstone 3 extended the application with unified checkout across multiple payment methods.

The project also demonstrates configurable payment routing, provider selection, fallback handling, risk classification and routing audit information.

By applying interfaces, polymorphism and separation of responsibilities, PayNest provides a flexible structure that can be extended with additional payment methods and routing capabilities.
