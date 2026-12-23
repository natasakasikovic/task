package expenses.policy.rules;

import expenses.enums.Category;
import expenses.config.PolicyConfig;
import expenses.policy.ExpenseContext;
import expenses.policy.Verdict;
import expenses.policy.interfaces.ExpenseRule;

import java.util.Optional;

import static expenses.enums.Decision.APPROVED;
import static expenses.enums.Decision.REJECTED;

public record MealRule(PolicyConfig limits) implements ExpenseRule {
    @Override
    public Optional<Verdict> evaluate(ExpenseContext context) {
        if (context.category() != Category.MEAL) {
            return Optional.empty();
        }
        var facts = context.facts();
        if (facts.clientMeal() && (facts.clientName() == null || facts.clientName().isBlank())) {
            return Optional.of(new Verdict(REJECTED, "Client meal requires a named client."));
        }
        var cap = facts.clientMeal() ? limits.clientMeal() : limits.meal();
        String label = facts.clientMeal() ? "Named client meal" : "Business meal";
        return Optional.of(context.amount().compareTo(cap) > 0
                ? new Verdict(REJECTED, label + " exceeds EUR " + cap + ".")
                : new Verdict(APPROVED, label + " is within EUR " + cap + "."));
    }
}
