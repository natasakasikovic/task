package expenses.policy.rules;

import expenses.enums.Category;
import expenses.policy.ExpenseContext;
import expenses.policy.Verdict;
import expenses.policy.interfaces.ExpenseRule;

import java.math.BigDecimal;
import java.util.Optional;

import static expenses.enums.Decision.APPROVED;
import static expenses.enums.Decision.MANUAL_REVIEW;
import static expenses.enums.Decision.REJECTED;

public record AccommodationRule(BigDecimal night) implements ExpenseRule {
    @Override
    public Optional<Verdict> evaluate(ExpenseContext context) {
        if (context.category() != Category.ACCOMMODATION) {
            return Optional.empty();
        }
        return Optional.of(checkRoomCharges(context));
    }

    private Verdict checkRoomCharges(ExpenseContext context) {
        var facts = context.facts();
        var receipt = context.receipt();
        int nights = facts.getNights();
        if (nights < 1) {
            return new Verdict(MANUAL_REVIEW, "Verify the number of nights on the hotel bill.");
        }
        BigDecimal rooms = BigDecimal.ZERO;
        int roomLines = 0;
        BigDecimal highest = BigDecimal.ZERO;
        for (int i = 0; i < receipt.items().size(); i++) {
            if (facts.getCategories().get(i) == Category.ACCOMMODATION) {
                var price = receipt.items().get(i).amount();
                rooms = rooms.add(price);
                highest = highest.max(price);
                roomLines++;
            }
        }
        if (rooms.compareTo(night.multiply(BigDecimal.valueOf(nights))) > 0
                || (roomLines == nights && highest.compareTo(night) > 0)) {
            return new Verdict(REJECTED, "Room charges exceed EUR " + night + " per night.");
        }
        String duration = nights == 1 ? "1 night" : nights + " nights";
        return new Verdict(APPROVED, "Room charges of EUR " + rooms + " for " + duration + " meet the nightly limit.");
    }
}
