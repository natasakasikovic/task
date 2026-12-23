package expenses.service;

import expenses.exceptions.DocumentReadException;
import expenses.io.ReceiptReader;
import expenses.model.Claim;
import expenses.model.Receipt;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

final class ReceiptBatch {
    private final Map<String, Receipt> byFilename = new HashMap<>();
    private final Map<String, Integer> submissions = new HashMap<>();

    // Count every submission before evaluating the first copy of a duplicate.
    ReceiptBatch(List<Claim> claims, Path directory, ReceiptReader reader) {
        for (Claim claim : claims) {
            try {
                Receipt receipt = byFilename.computeIfAbsent(claim.getDocument(), file -> reader.read(directory, file));
                submissions.merge(receipt.text(), 1, Integer::sum);
            } catch (DocumentReadException e) {
                System.err.println("Claim " + claim.getId() + ": " + e.getMessage());
            }
        }
    }

    Optional<Receipt> find(Claim claim) {
        return Optional.ofNullable(byFilename.get(claim.getDocument()));
    }

    boolean isDuplicate(Receipt receipt) {
        return submissions.getOrDefault(receipt.text(), 0) > 1;
    }
}
