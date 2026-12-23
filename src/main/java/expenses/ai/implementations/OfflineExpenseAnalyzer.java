package expenses.ai.implementations;

import expenses.ai.interfaces.ExpenseAnalyzer;
import expenses.enums.Category;
import expenses.model.Claim;
import expenses.model.ExtractedExpense;
import expenses.model.Receipt;

import java.util.Locale;
import java.util.regex.Pattern;

import static expenses.enums.Category.*;

/** Deterministic smoke-test substitute. Never used implicitly for a live Gemini run. */
public class OfflineExpenseAnalyzer implements ExpenseAnalyzer {
    private static final Pattern NIGHTS = Pattern.compile("\\b(\\d+) nights?\\b");
    private static final Pattern CLIENT = Pattern.compile("(?i)\\bclient\\s*[,\\-:]?\\s+(.+)");
    private static final Pattern LATE_RIDE = Pattern.compile("time:\\s*0[0-4]:");

    @Override
    public ExtractedExpense analyze(Receipt receipt, Claim claim) {
        String document = receipt.text().toLowerCase(Locale.ROOT);
        String description = claim.getDescription().toLowerCase(Locale.ROOT);
        var items = receipt.items().stream().map(i -> i.description().toLowerCase(Locale.ROOT)).toList();
        var categories = items.stream().map(this::category).toList();
        var client = CLIENT.matcher(claim.getDescription());
        boolean taxi = document.contains("taxi");
        boolean purpose = description.matches(".*(work|business|client|cleint|meeting|meetng|trip|conference|trade fair|team|colleague|office|development|project|course|license|keyboard|presentation|contract).*");
        int nights = items.stream().flatMap(s -> NIGHTS.matcher(s).results())
                .mapToInt(m -> Integer.parseInt(m.group(1))).sum();
        return ExtractedExpense.builder()
                .categories(categories)
                .containsAlcohol(items.stream().anyMatch(i -> i.matches(".*\\b(beer|brandy|wine|vodka|whisky|rum|cocktail)\\b.*")))
                .personalExpense(items.stream().anyMatch(i -> i.contains("game controller") || i.contains("video game")))
                .clearBusinessPurpose(purpose)
                .clientMeal(categories.contains(MEAL) && description.contains("client"))
                .clientName(client.find() ? client.group(1) : "")
                .nights(nights)
                .taxi(taxi)
                .publicTransport(!taxi && categories.contains(TRANSPORT) && document.matches("(?s).*(bus|train|monthly pass|rail).*"))
                .conflictingEvidence(taxi && LATE_RIDE.matcher(document).find())
                .build();
    }

    private Category category(String item) {
        if (item.matches(".*(room rental|printing|translation|installation|course|services|day pass).*")) return SERVICES;
        if (item.matches(".*(room|night|lodging).*")) return ACCOMMODATION;
        if (item.matches(".*(ticket|ride:|monthly pass|parking).*")) return TRANSPORT;
        if (item.matches(".*(license|software|pro plan|video game|subscription).*")) return SOFTWARE;
        if (item.matches(".*(keyboard|mouse|laptop|monitor|controller|headset).*")) return EQUIPMENT;
        if (item.matches(".*(steak|soup|burger|pastry|yogurt|water|salad|beer|brandy|wine|schnitzel|juice|sea bass|pasta|souffle|dinner|lemonade).*")) return MEAL;
        return OTHER;
    }
}
