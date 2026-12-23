package expenses.policy;

import expenses.config.PolicyConfig;
import expenses.enums.Category;
import expenses.model.Claim;
import expenses.model.ExtractedExpense;
import expenses.model.Receipt;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static expenses.enums.Decision.*;
import static org.junit.jupiter.api.Assertions.*;

class PolicyChainTest {
    private final Receipt receipt = new Receipt("Ticket", BigDecimal.TEN,
            List.of(new Receipt.Item("Bus", BigDecimal.TEN)));
    private final Claim claim = Claim.builder().amountEur(BigDecimal.TEN).build();
    private final ExtractedExpense facts = ExtractedExpense.builder()
            .categories(List.of(Category.TRANSPORT)).publicTransport(true).build();

    @Test
    void passesOnEmptyAndStopsAtFirstVerdict() {
        var engine = new PolicyEngine(List.of(
                context -> Optional.empty(),
                context -> Optional.of(new Verdict(APPROVED, "Accepted")),
                context -> fail("The chain should have stopped")
        ));

        assertEquals(APPROVED, engine.evaluate(claim, receipt, facts, false).getDecision());
    }

    @Test
    void fallsBackToManualReviewWhenNoRuleApplies() {
        var engine = new PolicyEngine(List.of(context -> Optional.empty()));
        assertEquals(MANUAL_REVIEW, engine.evaluate(claim, receipt, facts, false).getDecision());
    }

    @Test
    void duplicateTakesPriorityOverMismatchAndPublicTransport() {
        var engine = new PolicyEngine(PolicyConfig.load());
        var overclaim = Claim.builder().amountEur(new BigDecimal("30")).build();

        var duplicate = engine.evaluate(overclaim, receipt, facts, true);
        assertEquals(MANUAL_REVIEW, duplicate.getDecision());
        assertTrue(duplicate.getReasoning().contains("duplicate"));
        assertEquals(REJECTED, engine.evaluate(overclaim, receipt, facts, false).getDecision());
        assertEquals(APPROVED, engine.evaluate(claim, receipt, facts, false).getDecision());
    }
}
