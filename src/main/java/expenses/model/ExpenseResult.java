package expenses.model;

import expenses.enums.Category;
import expenses.enums.Decision;

import java.math.BigDecimal;

public record ExpenseResult(
        String id,
        Category category,
        BigDecimal amountEur,
        Decision decision,
        String reasoning
) {}
