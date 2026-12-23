package expenses.io;

import expenses.exceptions.DocumentReadException;
import expenses.model.Receipt;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

public class PdfReader implements ReceiptReader {
    private final ReceiptParser parser = new ReceiptParser();

    @Override
    public Receipt read(Path directory, String filename) {
        try {
            Path file = directory.resolve(filename).normalize();
            if (!directory.equals(file.getParent()) || Files.isSymbolicLink(file) || !filename.endsWith(".pdf")) {
                throw new IOException("Invalid PDF path");
            }
            return parser.parse(read(file), filename);
        } catch (InvalidPathException | IOException e) {
            throw new DocumentReadException(filename, e);
        }
    }

    public String read(Path file) {
        try (var document = Loader.loadPDF(file.toFile())) {
            return new PDFTextStripper().getText(document);
        } catch (IOException e) {
            throw new DocumentReadException(file.toString(), e);
        }
    }
}
