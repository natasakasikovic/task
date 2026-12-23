package expenses.policy.rules;

import expenses.enums.Category;
import expenses.policy.ExpenseContext;
import expenses.policy.Verdict;
import expenses.policy.interfaces.ExpenseRule;

import java.math.BigDecimal;
import java.util.Optional;

import static expenses.enums.Decision.APPROVED;
import static expenses.enums.Decision.MANUAL_REVIEW;

public record PurchaseRule(BigDecimal cap) implements ExpenseRule {
    @Override
    public Optional<Verdict> evaluate(ExpenseContext context) {
        Category category = context.category();
        if (category != Category.SOFTWARE && category != Category.EQUIPMENT && category != Category.SERVICES) {
            return Optional.empty();
        }
        return Optional.of(context.amount().compareTo(cap) > 0
                ? new Verdict(MANUAL_REVIEW, "Verify authorization for a purchase above EUR " + cap + ".")
                : new Verdict(APPROVED, "Business purchase is within the EUR " + cap + " limit."));
    }
}
