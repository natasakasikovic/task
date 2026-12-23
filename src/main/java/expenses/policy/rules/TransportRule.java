package expenses.policy.rules;

import expenses.enums.Category;
import expenses.policy.ExpenseContext;
import expenses.policy.Verdict;
import expenses.policy.interfaces.ExpenseRule;

import java.util.Optional;

import static expenses.enums.Decision.APPROVED;
import static expenses.enums.Decision.MANUAL_REVIEW;

public final class TransportRule implements ExpenseRule {
    @Override
    public Optional<Verdict> evaluate(ExpenseContext context) {
        if (context.category() != Category.TRANSPORT) {
            return Optional.empty();
        }
        return Optional.of(context.facts().isTaxi()
                ? new Verdict(APPROVED, "Taxi ride has a documented business purpose.")
                : new Verdict(MANUAL_REVIEW, "Verify the transport type and route."));
    }
}
