package expenses.ai.interfaces;

import expenses.model.Claim;
import expenses.model.ExtractedExpense;
import expenses.model.Receipt;

@FunctionalInterface
public interface ExpenseAnalyzer {
    ExtractedExpense analyze(Receipt receipt, Claim claim) throws InterruptedException;
}
