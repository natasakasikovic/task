package expenses.model;

import expenses.enums.Category;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Builder
public record ExpenseAnalysis(
        List<Category> categories,
        boolean containsAlcohol,
        boolean personalExpense,
        boolean clearBusinessPurpose,
        boolean clientMeal,
        String clientName,
        int nights,
        boolean publicTransport,
        boolean taxi,
        boolean conflictingEvidence
) {
    public ExpenseAnalysis {
        categories = List.copyOf(categories);
    }

    public Category dominantCategory(Receipt receipt) {
        if (categories.size() != receipt.items().size()) {
            throw new IllegalArgumentException("Each receipt item requires one category.");
        }
        var totals = new EnumMap<Category, BigDecimal>(Category.class);
        for (int i = 0; i < categories.size(); i++) {
            totals.merge(categories.get(i), receipt.items().get(i).amount(), BigDecimal::add);
        }
        return totals.entrySet().stream()
                .max(Comparator.comparing(entry -> entry.getValue().abs()))
                .map(Map.Entry::getKey).orElse(Category.OTHER);
    }
}
