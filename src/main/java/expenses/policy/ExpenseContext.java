package expenses.policy;

import expenses.enums.Category;
import expenses.model.Claim;
import expenses.model.ExtractedExpense;
import expenses.model.Receipt;

import java.math.BigDecimal;

public record ExpenseContext(Claim claim, Receipt receipt, ExtractedExpense facts,
                             Category category, boolean duplicate) {
    public BigDecimal amount() {
        return receipt.total();
    }
}
