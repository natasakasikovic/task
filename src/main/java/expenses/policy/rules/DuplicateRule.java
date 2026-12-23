package expenses.policy.rules;

import expenses.policy.ExpenseContext;
import expenses.policy.Verdict;
import expenses.policy.interfaces.ExpenseRule;

import java.util.Optional;

import static expenses.enums.Decision.MANUAL_REVIEW;

public final class DuplicateRule implements ExpenseRule {
    @Override
    public Optional<Verdict> evaluate(ExpenseContext context) {
        if (context.duplicate()) {
            return Optional.of(new Verdict(MANUAL_REVIEW, "Check which submission of this duplicate document should be paid."));
        }
        return Optional.empty();
    }
}
