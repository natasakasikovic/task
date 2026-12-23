package expenses.policy.rules;

import expenses.enums.Category;
import expenses.policy.ExpenseContext;
import expenses.policy.Verdict;
import expenses.policy.interfaces.ExpenseRule;

import java.util.Optional;

import static expenses.enums.Decision.APPROVED;

public final class PublicTransportRule implements ExpenseRule {
    @Override
    public Optional<Verdict> evaluate(ExpenseContext context) {
        if (context.category() == Category.TRANSPORT && context.facts().isPublicTransport() && !context.facts().isTaxi()) {
            return Optional.of(new Verdict(APPROVED, "Public transport is covered by policy."));
        }
        return Optional.empty();
    }
}
