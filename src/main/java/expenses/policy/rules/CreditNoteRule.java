package expenses.policy.rules;

import expenses.policy.ExpenseContext;
import expenses.policy.Verdict;
import expenses.policy.interfaces.ExpenseRule;

import java.util.Optional;

import static expenses.enums.Decision.MANUAL_REVIEW;

public final class CreditNoteRule implements ExpenseRule {
    @Override
    public Optional<Verdict> evaluate(ExpenseContext context) {
        if (context.amount().signum() < 0) {
            return Optional.of(new Verdict(MANUAL_REVIEW, "Match this credit note to the original reimbursement."));
        }
        return Optional.empty();
    }
}
