package expenses.policy.rules;

import expenses.policy.ExpenseContext;
import expenses.policy.Verdict;
import expenses.policy.interfaces.ExpenseRule;

import java.util.Optional;

import static expenses.enums.Decision.MANUAL_REVIEW;

public final class BusinessPurposeRule implements ExpenseRule {
    @Override
    public Optional<Verdict> evaluate(ExpenseContext context) {
        if (!context.facts().isClearBusinessPurpose()) {
            return Optional.of(new Verdict(MANUAL_REVIEW, "Ask the employee to document the business purpose."));
        }
        return Optional.empty();
    }
}
