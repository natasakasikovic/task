package expenses.policy;

import expenses.config.PolicyConfig;
import expenses.enums.Category;
import expenses.enums.Decision;
import expenses.model.Claim;
import expenses.model.ExtractedExpense;
import expenses.model.Receipt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;

import static expenses.enums.Category.*;
import static expenses.enums.Decision.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PolicyEngineTest {
    private final PolicyEngine policy = new PolicyEngine(PolicyConfig.load());

    private Decision decide(String amount, Category category, ExtractedExpense.ExtractedExpenseBuilder builder) {
        var total = new BigDecimal(amount);
        var claim = Claim.builder().amountEur(total).build();
        var receipt = new Receipt("", total, List.of(new Receipt.Item("item", total)));
        return policy.evaluate(claim, receipt, builder.categories(List.of(category)).build(), false).getDecision();
    }

    @Test
    void usesInjectedLimitsWithoutChangingTheDefaultPolicy() {
        var cap = BigDecimal.TEN;
        var custom = new PolicyEngine(new PolicyConfig(cap, cap, cap, cap));
        var amount = new BigDecimal("15");
        var claim = Claim.builder().amountEur(amount).build();
        var receipt = new Receipt("", amount, List.of(new Receipt.Item("lunch", amount)));
        var facts = ExtractedExpense.builder().clearBusinessPurpose(true).categories(List.of(MEAL)).build();

        assertEquals(REJECTED, custom.evaluate(claim, receipt, facts, false).getDecision());
        assertEquals(APPROVED, policy.evaluate(claim, receipt, facts, false).getDecision());
    }

    @ParameterizedTest
    @CsvSource({
            "30,MEAL,APPROVED", "30.01,MEAL,REJECTED", "200,EQUIPMENT,APPROVED",
            "200.01,SOFTWARE,MANUAL_REVIEW", "200,SERVICES,APPROVED", "-10,SOFTWARE,MANUAL_REVIEW",
            "120,ACCOMMODATION,APPROVED", "120.01,ACCOMMODATION,REJECTED", "1,OTHER,MANUAL_REVIEW"
    })
    void limits(String amount, Category category, Decision expected) {
        assertEquals(expected, decide(amount, category, ExtractedExpense.builder().clearBusinessPurpose(true).nights(1)));
    }

    @Test
    void clientMealRequiresNameAndRespectsCap() {
        var meal = ExtractedExpense.builder().clientMeal(true).clearBusinessPurpose(true);
        assertEquals(REJECTED, decide("60", MEAL, meal));
        assertEquals(APPROVED, decide("80", MEAL, meal.clientName("Example")));
        assertEquals(REJECTED, decide("80.01", MEAL, meal));
        assertEquals(REJECTED, decide("20", MEAL, meal.containsAlcohol(true)));
    }

    @Test
    void publicTransportAndTaxiHaveDifferentRequirements() {
        assertEquals(APPROVED, decide("20", TRANSPORT, ExtractedExpense.builder().publicTransport(true)));
        assertEquals(MANUAL_REVIEW, decide("20", TRANSPORT, ExtractedExpense.builder().taxi(true)));
        assertEquals(REJECTED, decide("20", TRANSPORT, ExtractedExpense.builder().taxi(true).personalExpense(true)));
    }

    @Test
    void aggregatesItemsBeforeSelectingTheCategory() {
        var receipt = new Receipt("", new BigDecimal("110"), List.of(
                new Receipt.Item("a", new BigDecimal("30")), new Receipt.Item("b", new BigDecimal("30")),
                new Receipt.Item("c", new BigDecimal("50"))));
        var facts = ExtractedExpense.builder().categories(List.of(SERVICES, SERVICES, EQUIPMENT)).build();
        assertEquals(SERVICES, facts.dominantCategory(receipt));
    }
}
