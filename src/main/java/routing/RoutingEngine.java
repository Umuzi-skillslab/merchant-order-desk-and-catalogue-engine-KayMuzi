package routing;

import domain.Transaction;
import java.util.List;

public interface RoutingEngine {

    // Route a transaction without historical transaction data.
    RouteDecision route(Transaction transaction);

    // Route a transaction using historical transaction data for risk evaluation.
    RouteDecision route(
            Transaction transaction,
            List<Transaction> history);
}
