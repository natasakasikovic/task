package expenses.model;

import java.math.BigDecimal;
import java.util.List;

public record Receipt(String text, BigDecimal total, List<Item> items) {
    public Receipt {
        items = List.copyOf(items);
    }

    public record Item(String description, BigDecimal amount) {}

    public boolean reconciles() {
        return !items.isEmpty() && items.stream().map(Item::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(total) == 0;
    }
}
