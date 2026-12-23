package expenses.policy.interfaces;

import expenses.policy.ExpenseContext;
import expenses.policy.Verdict;

import java.util.Optional;

@FunctionalInterface
public interface ExpenseRule {
    /** Return a verdict to stop the chain, or empty to pass the claim to the next rule. */
    Optional<Verdict> evaluate(ExpenseContext context);
}
