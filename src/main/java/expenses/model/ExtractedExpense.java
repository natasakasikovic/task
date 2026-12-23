package expenses.model;

import expenses.enums.Category;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Map;
import java.util.List;

@Getter
@Builder
public class ExtractedExpense {
    private final List<Category> categories;
    private final boolean containsAlcohol;
    private final boolean personalExpense;
    private final boolean clearBusinessPurpose;
    private final boolean clientMeal;
    private final String clientName;
    private final int nights;
    private final boolean publicTransport;
    private final boolean taxi;
    private final boolean conflictingEvidence;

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
