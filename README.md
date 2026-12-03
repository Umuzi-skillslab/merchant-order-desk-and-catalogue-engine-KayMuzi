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
| Amount threshold | R5,000.00 |
| Primary provider for amounts at or below R5,000 | PROVIDER_A |
| Primary provider for amounts above R5,000 | PROVIDER_B |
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

PayNest evaluates each transaction using amount-based and transaction-frequency indicators.

The evaluator calculates separate risk scores for these indicators and combines them to determine the final risk classification.

### Amount-Based Risk Scoring

| Transaction Amount | Risk Score |
|---|---:|
| R5,000.00 or below | 0 |
| Above R5,000.00 up to R15,000.00 | 1 |
| Above R15,000.00 | 2 |

### Transaction-Frequency Risk Scoring

The evaluator examines previous transactions from the same bank within a five-minute window. The current transaction is included in the transaction count.

| Transactions Within Five Minutes | Risk Score |
|---|---:|
| 1–2 transactions | 0 |
| 3–4 transactions | 2 |
| 5 or more transactions | 3 |

Transactions from different banks are assessed separately.

### Risk Classification

The amount-based and frequency-based scores are added together to determine the final risk level.

| Combined Risk Score | Risk Classification |
|---|---|
| 0–1 | LOW |
| 2–3 | MEDIUM |
| 4 or higher | HIGH |

For example:

- A transaction of R8,000.00 with no transaction history receives a score of 1 and is classified as LOW.
- A transaction of R20,000.00 with no transaction history receives a score of 2 and is classified as MEDIUM.
- Three transactions involving the same bank within five minutes receive a frequency score of 2 and are classified as MEDIUM if there are no additional risk points.
- Five transactions involving the same bank within five minutes receive a frequency score of 3. Combined with a R20,000.00 transaction, the total score is 5 and the classification is HIGH.

The risk classification is included in the routing decision and recorded by the routing audit logger.

**Risk-handling approach:** In the current implementation, LOW, MEDIUM and HIGH risk levels are recorded for monitoring and traceability. The risk classification does not independently block payment execution.

The frequency assessment currently uses the bank identifier as its grouping criterion because the transaction model does not include a customer or account identifier. This is a limitation of the demonstration model.

**Design consideration:** This is a simplified demonstration of risk-based payment routing. A production implementation would require more comprehensive fraud indicators, customer-level transaction history, configurable thresholds and additional security controls.

---

## Technologies Used

| Technology | Purpose |
|---|---|
| Java 21 | Application development |
| Apache Maven | Project management and