package expenses.policy.rules;

import expenses.policy.ExpenseContext;
import expenses.policy.Verdict;
import expenses.policy.interfaces.ExpenseRule;

import java.util.Optional;

import static expenses.enums.Decision.REJECTED;

public final class AmountMismatchRule implements ExpenseRule {
    @Override
    public Optional<Verdict> evaluate(ExpenseContext context) {
        var claimed = context.claim().getAmountEur();
        if (context.amount().compareTo(claimed) != 0) {
            String reason = "Claimed EUR " + claimed + " differs from the receipt total of EUR " + context.amount() + ".";
            return Optional.of(new Verdict(REJECTED, reason));
        }
        return Optional.empty();
    }
}
