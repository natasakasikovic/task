package expenses.ai.interfaces;

import expenses.model.Claim;
import expenses.model.ExpenseAnalysis;
import expenses.model.Receipt;

@FunctionalInterface
public interface ExpenseAnalyzer {
    ExpenseAnalysis analyze(Receipt receipt, Claim claim) throws InterruptedException;
}
