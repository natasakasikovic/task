package expenses.policy.rules;

import expenses.policy.ExpenseContext;
import expenses.policy.Verdict;
import expenses.policy.interfaces.ExpenseRule;

import java.util.Optional;

import static expenses.enums.Decision.REJECTED;

public final class PersonalExpenseRule implements ExpenseRule {
    @Override
    public Optional<Verdict> evaluate(ExpenseContext context) {
        if (context.facts().isPersonalExpense()) {
            return Optional.of(new Verdict(REJECTED, "The document shows a personal purchase."));
        }
        return Optional.empty();
    }
}
