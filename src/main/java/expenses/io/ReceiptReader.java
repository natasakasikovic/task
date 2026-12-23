package expenses.io;

import expenses.model.Receipt;

import java.nio.file.Path;

@FunctionalInterface
public interface ReceiptReader {
    Receipt read(Path directory, String filename);
}
