package expenses.io;

import expenses.exceptions.ClaimReadException;
import expenses.model.Claim;
import org.apache.commons.csv.CSVFormat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class ClaimReader {
    public List<Claim> read(Path path) {
        var format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build();
        List<Claim> claims = new ArrayList<>();

        try (var reader = Files.newBufferedReader(path);
             var rows = format.parse(reader)) {
            for (var row : rows) {
                claims.add(new Claim(
                        row.get("id"),
                        row.get("employee"),
                        LocalDate.parse(row.get("submitted_date")),
                        new BigDecimal(row.get("amount_eur")),
                        row.get("description"),
                        row.get("document")
                ));
            }
        } catch (IOException | UncheckedIOException | IllegalArgumentException | DateTimeParseException e) {
            throw new ClaimReadException(path.toString(), e);
        }
        return claims;
    }
}
