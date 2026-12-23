package expenses.policy.rules;

import expenses.policy.ExpenseContext;
import expenses.policy.Verdict;
import expenses.policy.interfaces.ExpenseRule;

import java.util.Optional;

import static expenses.enums.Decision.MANUAL_REVIEW;

public final class ConflictingEvidenceRule implements ExpenseRule {
    @Override
    public Optional<Verdict> evaluate(ExpenseContext context) {
        if (context.facts().isConflictingEvidence()) {
            return Optional.of(new Verdict(MANUAL_REVIEW, "Verify that the receipt items and circumstances support the stated purpose."));
        }
        return Optional.empty();
    }
}
