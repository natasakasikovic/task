package expenses.policy;

import expenses.config.PolicyConfig;
import expenses.enums.Decision;
import expenses.model.Claim;
import expenses.model.ExpenseResult;
import expenses.model.ExtractedExpense;
import expenses.model.Receipt;
import expenses.policy.interfaces.ExpenseRule;
import expenses.policy.rules.*;

import java.util.List;

public final class PolicyEngine {
    private final List<ExpenseRule> rules;

    public PolicyEngine(PolicyConfig limits) {
        this(List.of(
                new DuplicateRule(),
                new CreditNoteRule(),
                new AmountMismatchRule(),
                new AlcoholRule(),
                new PersonalExpenseRule(),
                new ConflictingEvidenceRule(),
                new PublicTransportRule(),
                new BusinessPurposeRule(),
                new MealRule(limits),
                new AccommodationRule(limits.night()),
                new TransportRule(),
                new PurchaseRule(limits.purchase())
        ));
    }

    public PolicyEngine(List<ExpenseRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public ExpenseResult evaluate(Claim claim, Receipt receipt, ExtractedExpense facts, boolean duplicate) {
        var category = facts.dominantCategory(receipt);
        var context = new ExpenseContext(claim, receipt, facts, category, duplicate);
        Verdict verdict = decide(context);
        return new ExpenseResult(claim.getId(), category, receipt.total(), verdict.decision(), verdict.reason());
    }

    private Verdict decide(ExpenseContext context) {
        for (ExpenseRule rule : rules) {
            var verdict = rule.evaluate(context);
            if (verdict.isPresent()) {
                return verdict.get();
            }
        }
        return new Verdict(Decision.MANUAL_REVIEW, "Verify the item type and whether the policy covers it.");
    }
}
