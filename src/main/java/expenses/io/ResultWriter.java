package expenses.io;

import expenses.exceptions.ResultWriteException;
import expenses.model.ExpenseResult;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.io.BufferedWriter;
import java.io.IOException;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public class ResultWriter {
    public void write(Path path, List<ExpenseResult> results) {
        try (var writer = open(path);
             var csv = new CSVPrinter(writer, CSVFormat.DEFAULT)) {
            csv.printRecord("id", "category", "amount_eur", "decision", "reasoning");
            for (var result : results) {
                csv.printRecord(
                        result.getId(),
                        result.getCategory().name().toLowerCase(Locale.ROOT),
                        result.getAmountEur().setScale(2, RoundingMode.HALF_UP).toPlainString(),
                        result.getDecision(),
                        result.getReasoning()
                );
            }
        } catch (IOException e) {
            throw new ResultWriteException(path.toString(), e);
        }
    }

    private BufferedWriter open(Path path) throws IOException {
        Files.createDirectories(path.toAbsolutePath().getParent());
        return Files.newBufferedWriter(path);
    }
}
