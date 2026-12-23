package expenses.policy.rules;

import expenses.policy.ExpenseContext;
import expenses.policy.Verdict;
import expenses.policy.interfaces.ExpenseRule;

import java.util.Optional;

import static expenses.enums.Decision.REJECTED;

public final class AlcoholRule implements ExpenseRule {
    @Override
    public Optional<Verdict> evaluate(ExpenseContext context) {
        if (context.facts().isContainsAlcohol()) {
            return Optional.of(new Verdict(REJECTED, "The receipt includes non-reimbursable alcohol."));
        }
        return Optional.empty();
    }
}
