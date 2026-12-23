package expenses.io;

import expenses.exceptions.DocumentReadException;
import expenses.model.Receipt;
import expenses.model.Receipt.Item;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.regex.Pattern;

public final class ReceiptParser {
    private static final Pattern TOTAL = Pattern.compile("(?im)^\\s*TOTAL\\s+(-?\\d+[.,]\\d{2})\\s+EUR\\s*$");
    private static final Pattern ROW = Pattern.compile("(.+?)\\s+\\d+\\s+-?\\d+[.,]\\d{2}\\s+(-?\\d+[.,]\\d{2})$");

    public Receipt parse(String text, String filename) {
        var match = TOTAL.matcher(text);
        if (!match.find()) {
            throw new DocumentReadException(filename, new IllegalArgumentException("Missing EUR total"));
        }
        BigDecimal total = money(match.group(1));
        var items = new ArrayList<Item>();
        for (String line : text.substring(0, match.start()).lines().toList()) {
            var row = ROW.matcher(line.strip());
            if (row.matches()) {
                items.add(new Item(row.group(1), money(row.group(2))));
            } else if (!items.isEmpty()) {
                // Wrapped descriptions continue below the row with the price.
                Item last = items.remove(items.size() - 1);
                items.add(new Item(last.description() + " " + line.strip(), last.amount()));
            }
        }
        return new Receipt(text, total, items);
    }

    private static BigDecimal money(String number) {
        return new BigDecimal(number.replace(',', '.'));
    }
}
