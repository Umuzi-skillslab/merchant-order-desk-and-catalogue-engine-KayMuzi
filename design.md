# PayNest --- Technical Design Document

## 1. Purpose and Scope

This document describes the design of the Merchant Order Desk and
Catalogue Engine developed for PayNest. It focuses on the Capstone 3
enhancements: unified checkout across payment methods and the
configurable payment-routing demonstration.

The application is a coursework demonstration. Payment methods and
providers simulate processing; the system does not connect to real
banking or payment gateways and does not move real money.

The design has two related but separate flows:

1.  **Merchant checkout:** an order is checked out through a selected
    `PaymentMethod`, and the payment result is used to determine whether
    the order completes.
2.  **Payment routing:** a `Transaction` is evaluated against routing
    rules, a provider is selected where possible, and a separate
    execution service attempts processing through that provider.

The two flows demonstrate related payment concepts, but they should not
be confused: `PaymentMethod` represents a checkout payment rail, while
`PaymentProvider` represents a provider selected by the routing
demonstration.

## 2. Design Goals

The implementation aims to:

-   Keep order management separate from payment-specific behaviour.
-   Support multiple payment methods through one common interface.
-   Separate routing decisions from provider execution.
-   Make routing and risk policy values configurable rather than
    embedding them in evaluation logic.
-   Evaluate routing rules in a predictable, configurable priority
    order.
-   Define deterministic behaviour when rules have equal priorities.
-   Provide a fallback path when a preferred provider is unavailable,
    according to the fallback rule's configured priority.
-   Explain routing outcomes through decision reasons and audit traces.
-   Verify expected behaviour with automated JUnit tests.

## 3. High-Level Architecture

The application is organised into packages according to responsibility.

  -----------------------------------------------------------------------
  Package                             Responsibility
  ----------------------------------- -----------------------------------
  `app`                               Application entry point and
                                      demonstration setup

  `domain`                            Core business objects, including
                                      products, customers, orders, order
                                      items and routing transactions

  `service`                           Order-related application services

  `payment`                           Checkout payment contract,
                                      processor and payment method
                                      implementations

  `helpers`                           Supporting presentation utilities
                                      such as receipt formatting

  `config`                            Shared routing and risk-policy
                                      configuration

  `rules`                             Individual routing rules and their
                                      common contracts

  `routing`                           Routing engine, route decisions and
                                      decision logging

  `risk`                              Risk evaluation contract, risk
                                      levels and evaluator implementation

  `providers`                         Payment provider contract and
                                      provider implementations

  `execution`                         Execution of a transaction through
                                      the selected provider and execution
                                      result
  -----------------------------------------------------------------------

### 3.1 Merchant Checkout Flow

The merchant checkout flow uses polymorphism:

1.  The application creates an order and adds order items.
2.  The order calculates the total amount.
3.  A payment implementation is selected, such as `CardPayment`,
    `EftPayment`, `WalletPayment`, `PayFlexPayment` or
    `PayJustNowPayment`.
4.  The `Order` checkout flow delegates payment processing through the
    common `PaymentMethod` contract and `PaymentProcessor`.
5.  The payment implementation validates its own payment conditions and
    returns a success or failure result.
6.  The order is completed only when payment succeeds.
7.  `ReceiptFormatter` presents the successful order receipt.

The checkout code depends on the interface rather than a concrete
payment class. This means the selected payment implementation can change
without requiring a different checkout algorithm.

### 3.2 Payment Routing Flow

The routing demonstration follows a separate sequence:

1.  `Paynest` creates a shared `RoutingConfig`.
2.  Provider instances and routing rules are created.
3.  `DefaultRoutingEngine` receives the rules, providers and shared
    configuration.
4.  The engine evaluates transaction risk and sorts all supplied routing
    rules by configured priority.
5.  Rules are evaluated in that sorted order. The engine does not assign
    a special execution position based on a rule's type or ID.
6.  The engine returns a `RouteDecision` describing the selected
    provider or why no provider was selected.
7.  `DecisionLogger` records the decision trace.
8.  `PaymentExecutionService` attempts to execute the transaction
    through the selected provider.
9.  The execution result reports whether provider processing succeeded.

A routing decision and a successful payment execution are different
outcomes. The provider can be selected successfully while its processing
attempt can still fail.

## 4. Unified Checkout Design

### 4.1 PaymentMethod Contract

The `PaymentMethod` interface defines the common operations required by
the checkout flow:

``` java
public interface PaymentMethod {
    boolean processPayment(double amount);
    String getPaymentType();
}
```

Each payment class implements the contract and owns its payment-specific
behaviour.

The `PaymentProcessor` works with the interface rather than containing a
separate conditional branch for each payment type. This avoids coupling
the central checkout flow to individual payment implementations.

### 4.2 Validation and Failure Handling

The payment implementations reject non-positive payment amounts. The
wallet implementation additionally checks that the requested amount does
not exceed the available wallet balance.

The checkout flow also handles a missing payment method and a declined
payment. A failed payment must not be reported as a successfully
completed order.

### 4.3 Receipt Formatting

`ReceiptFormatter` is responsible for receipt presentation. Keeping
formatting outside the order and payment-processing responsibilities
avoids mixing console presentation with payment rules and order
calculations.

### 4.4 Extending the Checkout

To add another simulated payment method:

1.  Create a class implementing `PaymentMethod`.
2.  Implement `processPayment` and `getPaymentType`.
3.  Add validation and payment-specific behaviour inside that class.
4.  Select the new implementation in the application demonstration.
5.  Add unit tests for successful and unsuccessful processing.

The shared checkout flow does not need a new branch for every payment
method.

## 5. Configurable Payment Routing

### 5.1 RoutingConfig as the Policy Source

`RoutingConfig` is the central source of configuration for the routing
demonstration. It contains:

-   Provider identifiers and the fallback provider identifier.
-   Supported bank sets for Provider A and Provider B.
-   Provider A's maximum preferred-routing amount.
-   Medium and high transaction amount thresholds.
-   Risk scores assigned to amount and frequency indicators.
-   Medium and high transaction-frequency counts.
-   The transaction-frequency time window.
-   Medium and high combined-risk classification thresholds.

The same configuration object is passed to the routing engine and risk
evaluator. The risk evaluator is created with the configuration through
constructor injection:

``` java
new BasicRiskEvaluator(config)
```

The routing engine is also constructed with the shared configuration:

``` java
new DefaultRoutingEngine(rules, providers, config)
```

This makes the policy explicit at application setup and avoids embedding
policy values in the evaluator. Tests use
`RoutingTestFixtures.createConfig()` so that test scenarios use a
consistent policy.

### 5.2 Configured Provider Policy

  Setting                                       Configured value
  --------------------------------------------- ------------------
  Provider A identifier                         `PROVIDER_A`
  Provider A supported banks                    FNB, CAPITEC
  Provider B identifier                         `PROVIDER_B`
  Provider B supported banks                    ABSA, CAPITEC
  Provider A maximum preferred-routing amount   R5,000.00
  Preferred provider at or below R5,000.00      `PROVIDER_A`
  Preferred provider above R5,000.00            `PROVIDER_B`
  Fallback provider                             `PROVIDER_A`

The amount threshold determines the preferred provider; it does not
override provider eligibility. The bank-support rule checks whether at
least one configured provider supports the transaction's bank. The
amount-routing rule then selects the preferred eligible provider. If the
preferred provider cannot be used, the rule can select the alternative
provider when that provider supports the bank.

### 5.3 Rule Priorities and Deterministic Ordering

`DefaultRoutingEngine` uses the priorities supplied when routing rules
are constructed. It sorts the complete rule list before evaluating a
transaction.

The ordering policy is:

1.  **Ascending numeric priority:** a lower priority number is evaluated
    before a higher priority number.
2.  **Alphabetical rule ID tie-breaker:** if two rules have the same
    priority, the rule with the alphabetically earlier `getRuleId()`
    value is evaluated first.
3.  **No rule-type exceptions:** `BANK_SUPPORT`, `AMOUNT_ROUTING`,
    `FALLBACK` and any future rule are sorted by the same comparator.
    The engine does not extract a particular rule and force it to run
    first or last.
4.  **First usable selection wins:** rules are evaluated in sorted
    order. A rule that does not match, does not select a provider,
    selects an unregistered provider, or selects an unavailable provider
    does not end evaluation. The engine continues to the next rule. The
    first matching rule that selects a registered and available provider
    produces the routing decision.

The alphabetical tie-breaker makes ordering deterministic even if rules
are supplied in a different registration order. It also makes the result
easier to reproduce during testing and review.

The current application demonstration configures the rules as follows:

  ------------------------------------------------------------------------
  Rule                           Configured priority Responsibility
  --------------------- ---------------------------- ---------------------
  `BankSupportRule`                                1 Matches when at least
  (`BANK_SUPPORT`)                                   one configured
                                                     provider supports the
                                                     transaction's bank.
                                                     It does not itself
                                                     select a provider.

  `AmountRoutingRule`                              2 Selects the preferred
  (`AMOUNT_ROUTING`)                                 eligible provider
                                                     based on the amount
                                                     threshold, or an
                                                     eligible alternative
                                                     if necessary.

  `FallbackRule`                                  99 Selects the
  (`FALLBACK`)                                       configured fallback
                                                     provider when the
                                                     rule matches and
                                                     earlier rules have
                                                     not produced an
                                                     available provider.
  ------------------------------------------------------------------------

These values describe the current demonstration configuration, not
hardcoded execution stages. The fallback rule is considered later in
this particular setup because its configured priority is `99`. If its
priority were changed to a lower number, it would be evaluated earlier.
This is an intentional consequence of making configured priorities
control execution.

The priorities of rules with different IDs are compared numerically
first. When two rules share a priority, their IDs determine their order
alphabetically.

### 5.4 Routing Decision Sequence

The routing sequence is priority-driven:

``` text
Transaction received
        |
        v
Evaluate transaction risk
        |
        v
Sort all rules by:
1. ascending priority
2. alphabetical rule ID for equal priorities
        |
        v
Evaluate next rule in sorted order
        |
        +---- Rule does not match
        |          |
        |          v
        |     Continue to next rule
        |
        +---- Rule matches but selects no provider
        |          |
        |          v
        |     Continue to next rule
        |
        +---- Selected provider is missing or unavailable
        |          |
        |          v
        |     Continue to next rule
        |
        +---- Selected provider is registered and available
                   |
                   v
             Return RouteDecision
        |
        v
No usable provider selected by any rule
        |
        v
Return decision with no selected provider
```

The actual configured priorities determine which rule is evaluated at
each point. The diagram describes the engine's general algorithm rather
than imposing a fixed order based on rule type.

The unsupported-bank scenario does not use fallback because the
configured rules do not match a bank that neither provider supports. The
fallback rule must also confirm that its configured fallback provider
supports the transaction's bank.

## 6. Risk Assessment Policy

### 6.1 Inputs and Scope

`BasicRiskEvaluator` evaluates a current `Transaction` and, when
supplied, a list of historical transactions. It rejects a null current
transaction and a null history list.

The current implementation uses the bank identifier to group transaction
history. It does not have a customer or account identifier in the
transaction model, so this is a demonstration-level frequency indicator
rather than a customer-specific fraud model.

### 6.2 Amount Risk

The amount score is based on the current transaction amount:

  Transaction amount                             Score
  -------------------------------------------- -------
  R5,000.00 or below                                 0
  Above R5,000.00 and at or below R15,000.00         1
  Above R15,000.00                                   2

The high threshold is checked before the medium threshold so that a
high-value transaction receives the higher amount score.

### 6.3 Frequency Risk

The evaluator counts historical transactions that:

-   Are not null.
-   Have the same bank identifier as the current transaction.
-   Have a timestamp no later than the current transaction timestamp.
-   Fall within the configured frequency window before the current
    transaction.

The current transaction is then added to the historical count.

  -----------------------------------------------------------------------
  Same-bank transactions in the                                     Score
  configured window, including   
  current                        
  ------------------------------ ----------------------------------------
  1--2                                                                  0

  3--4                                                                  2

  5 or more                                                             3
  -----------------------------------------------------------------------

The high-frequency threshold is checked before the medium-frequency
threshold.

### 6.4 Combined Risk Classification

The evaluator adds the amount score and frequency score:

``` text
combinedRiskScore = amountRiskScore + frequencyRiskScore
```

The configured classification thresholds are:

  Combined score   Risk level
  ---------------- ------------
  0--1             LOW
  2--3             MEDIUM
  4 or higher      HIGH

The high-risk threshold is evaluated before the medium-risk threshold.

### 6.5 Worked Examples

  -------------------------------------------------------------------------------
  Example           Amount score Frequency score           Total Classification
  -------------- --------------- --------------- --------------- ----------------
  R2,000, no                   0               0               0 LOW
  recent history                                                 

  R8,000, no                   1               0               1 LOW
  recent history                                                 

  R20,000, no                  2               0               2 MEDIUM
  recent history                                                 

  R1,000, three                0               2               2 MEDIUM
  same-bank                                                      
  transactions                                                   
  including                                                      
  current                                                        

  R20,000, five                2               3               5 HIGH
  same-bank                                                      
  transactions                                                   
  including                                                      
  current                                                        
  -------------------------------------------------------------------------------

### 6.6 Risk Handling

The risk evaluator classifies transactions and the routing decision
includes the resulting risk level. In the current implementation, the
risk level is recorded for monitoring and traceability; it does not
independently block payment execution or change the provider selection
policy.

A future policy could use risk levels to request additional
verification, hold a transaction for review or reject certain
transactions. Those behaviours are not claimed as implemented in this
version.

## 7. Decision Traces and Audit Logging

### 7.1 Recorded Decision Information

The routing decision trace includes:

-   The selected provider, or `NONE` if no provider qualifies.
-   The risk classification.
-   A human-readable reason describing the decision.
-   The routing rules that matched and contributed to the decision, as
    represented by `appliedRules`.
-   A boolean indication of whether the selected provider came from the
    `FALLBACK` rule.

`DecisionLogger` prints the routing audit information to the console.
This helps a developer or reviewer understand why a provider was
selected and whether fallback was required.

The current `appliedRules` list is not a complete record of every rule
evaluation: it records matched rules, not rules that returned `false`.
The decision reason can describe unmatched rules and provider
availability outcomes, but the current decision model does not expose a
separate structured evaluation entry for every rule. This is a known
auditability limitation and should not be interpreted as a full event
history.

### 7.2 Example: Primary Provider Selection

A CAPITEC transaction of R3,000.00 is within Provider A's configured
amount range. Both providers support CAPITEC, so Provider A is eligible
and selected.

The trace reports:

-   Selected provider: `PROVIDER_A`.
-   Risk level: `LOW` for the low-amount, no-history example.
-   Applied rules: `BANK_SUPPORT`, `AMOUNT_ROUTING`.
-   Fallback used: `false`.

### 7.3 Example: Fallback Selection

A CAPITEC transaction of R7,000.00 prefers Provider B because it exceeds
R5,000.00. If Provider B is unavailable, the amount-routing rule cannot
complete the selection with that provider. The engine continues
evaluating rules in priority order. With the demonstration priorities,
`FALLBACK` is evaluated later and can select Provider A, which also
supports CAPITEC.

The trace explains that Provider B was unavailable and that fallback
selected Provider A. The applied rules include `FALLBACK`, and the
fallback indicator is `true`.

### 7.4 Example: Unsupported Bank

For a transaction from `STANDARD_BANK`, neither configured provider
supports the bank. The bank-support, amount-routing and fallback rules
do not produce a usable provider selection.

The decision reports:

-   Selected provider: `NONE`.
-   No fallback provider selected.
-   Fallback used: `false`.
-   The reason identifies `STANDARD_BANK` as having no eligible
    provider.

This is intentional: fallback does not bypass the bank-support policy.

### 7.5 Audit Limitations

The current logger is console-based. It is useful for the coursework
demonstration, but it is not a persistent or tamper-resistant audit
store. A production system would normally require structured,
timestamped and durable audit events, correlation identifiers,
controlled access, retention rules and protection against sensitive data
being written to logs.

A future improvement would be a structured rule-evaluation trace
containing the rule ID, configured priority, whether the rule matched,
the provider considered and the reason evaluation continued or stopped.
That would distinguish all evaluated rules from the subset of matched
rules.

## 8. Separation of Routing and Execution

The routing engine answers the question: **Which configured provider
should be attempted for this transaction?**

The payment execution service answers the question: **What happened when
the system attempted to process the transaction through that provider?**

Keeping these stages separate has several advantages:

-   Routing rules can be tested without requiring a real payment
    gateway.
-   Provider implementations can change without rewriting the routing
    policy.
-   A routing decision can be inspected independently of execution
    outcome.
-   Execution failures can be represented separately from routing
    failures.

A selected provider does not guarantee successful execution. The
execution result is the outcome of the provider processing attempt.

## 9. Design Trade-offs

### 9.1 Interfaces and Polymorphism

**Decision:** Use `PaymentMethod` and `PaymentProvider` contracts rather
than embedding payment-specific behaviour in the order or routing
engine.

**Benefit:** The high-level flows depend on abstractions and can work
with multiple implementations.

**Trade-off:** Each implementation must correctly honour its interface
contract and have its own tests.

### 9.2 Centralised Configuration

**Decision:** Store routing and risk-policy values in `RoutingConfig`
and inject that configuration into the components that need it.

**Benefit:** Policy values are visible in one place, easier to review
and easier to vary in tests or future environments.

**Trade-off:** The configuration constructor has more parameters and
must validate that the supplied values form a sensible policy.

### 9.3 Rule-Based Routing and Priority Policy

**Decision:** Represent bank support, amount-based provider selection
and fallback as separate routing rules. The engine sorts all rules by
ascending configured priority and uses alphabetical rule ID as the
deterministic tie-breaker for equal priorities.

**Benefit:** Each rule has a focused responsibility. The engine does not
need hardcoded knowledge of rule types, and a new rule can be introduced
by implementing the routing-rule contract and assigning its priority.
Equal-priority behaviour is deterministic and independent of
registration order.

**Trade-off:** Priority values are part of the routing policy and must
be chosen carefully. Changing a priority can change which rule gets the
first opportunity to select a provider. Tests and the design document
must be updated when the configured policy changes. The current engine
returns after the first rule that produces a registered and available
provider, so rule ordering can materially affect the decision.

### 9.4 Risk Scoring

**Decision:** Use a simple additive score from transaction amount and
recent same-bank frequency.

**Benefit:** The policy is easy to explain, configure and test.

**Trade-off:** It is not a comprehensive fraud-detection model. It does
not use customer identity, account history, device information,
geography, merchant patterns or machine-learning signals.

### 9.5 Monetary Representation

**Decision:** The original merchant order and checkout coursework uses
`double` for monetary values, while the routing demonstration uses
`BigDecimal` for transaction amounts.

**Benefit:** This preserves the original coursework implementation while
using decimal arithmetic in the routing model.

**Trade-off:** `double` is not suitable for exact financial arithmetic
in production because binary floating-point values can introduce
precision differences. A production implementation should use
`BigDecimal` consistently, with an explicit currency and rounding
policy.

### 9.6 Simulated Processing

**Decision:** Payment methods and providers simulate processing rather
than connecting to external gateways.

**Benefit:** The application can demonstrate object-oriented design,
validation, routing and testing without external credentials or network
dependencies.

**Trade-off:** The simulation does not demonstrate gateway
authentication, settlement, reconciliation, idempotency, real network
failures or regulatory controls.

## 10. Testing Strategy and Verification

The project uses JUnit Jupiter 5.13.4 and Maven Surefire to discover and
execute automated tests.

The tests cover the main areas of behaviour:

-   Domain creation, order calculations and validation.
-   Payment method behaviour and checkout integration.
-   Invalid payment amounts and wallet insufficient-funds cases.
-   Provider processing.
-   Bank support, amount routing and fallback rules.
-   Risk amount scoring and frequency scoring.
-   Routing-engine decisions and risk classifications.
-   Configured rule-priority ordering and deterministic tie-breaking,
    once the dedicated ordering tests have been added and verified.

The following commands are used from the project root:

``` bash
mvn clean test
```

To run the tests and package the application:

``` bash
mvn clean package
```

**Verified on 9 December 2026:** `mvn clean test` completed with 56
tests, 0 failures, 0 errors and 0 skipped tests, and reported
`BUILD SUCCESS`. This run verified the priority-sorted engine against
the existing test suite. The dedicated priority-change and
equal-priority tests are a subsequent verification step and must be run
before claiming those specific behaviours have been tested.

The commands should be rerun after subsequent code changes. Maven
Surefire reports are generated under `target/surefire-reports`; the
`target` directory is a generated build directory and does not need to
be committed to source control.

## 11. Limitations and Future Improvements

The following improvements would be appropriate if the demonstration
were extended:

1.  **Customer- or account-level frequency checks:** Add stable
    customer/account identifiers to transactions and group history by
    that identifier instead of bank alone.
2.  **Persistent transaction history:** Replace caller-supplied
    in-memory history with a repository or datastore.
3.  **Persistent audit events:** Store structured decision and execution
    events with timestamps and correlation IDs.
4.  **Complete rule-evaluation trace:** Record each evaluated rule's ID,
    priority, match result, provider selection and evaluation outcome,
    rather than relying only on the matched-rule list and a
    human-readable reason.
5.  **More risk indicators:** Consider velocity across multiple windows,
    repeated declines, transaction geography, merchant risk and device
    signals.
6.  **Risk-based actions:** Add explicit configurable actions for
    high-risk transactions, such as review or additional verification,
    if required by the business policy.
7.  **Provider health and resilience:** Model provider availability,
    timeouts, retries and circuit breakers. Any retry design should
    account for idempotency to avoid duplicate payment attempts.
8.  **Consistent monetary types:** Use `BigDecimal` throughout the order
    and payment model, with an explicit currency and rounding strategy.
9.  **Externalised configuration:** Load environment-specific policy
    from validated configuration rather than hardcoding demonstration
    values in application setup.
10. **Real gateway integration:** If ever required, implement provider
    adapters with secure credentials, authenticated requests, safe error
    handling and reconciliation. This is outside the scope of the
    current coursework demonstration.

## 12. Conclusion

The PayNest application combines a merchant order workflow with a
polymorphic checkout design and a separate configurable payment-routing
demonstration.

The checkout design uses interfaces to support multiple payment methods
through one flow. The routing design separates provider selection, risk
assessment, decision logging and payment execution. Centralising routing
and risk settings in `RoutingConfig` makes the policy easier to
understand and adjust without rewriting the evaluator.

The routing engine now evaluates all routing rules using configured
ascending priorities, with alphabetical rule ID as the tie-breaker for
equal priorities. This makes rule ordering explicit, deterministic and
extensible without special-casing individual rule types in the engine.

The implementation demonstrates separation of responsibilities,
abstraction, polymorphism, configurable rule-based decisions, fallback
handling and automated testing, while clearly identifying the
limitations of a simulated payment system.
