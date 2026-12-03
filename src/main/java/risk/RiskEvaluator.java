package risk;

import domain.Transaction;
import java.util.List;

public interface RiskEvaluator {

    RiskLevel evaluate(Transaction transaction);

    RiskLevel evaluate(Transaction transaction, List<Transaction> history);
}