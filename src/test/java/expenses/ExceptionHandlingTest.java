package expenses;

import expenses.config.PolicyConfig;
import expenses.ai.implementations.OfflineExpenseAnalyzer;
import expenses.exceptions.AiServiceException;
import expenses.exceptions.ClaimReadException;
import expenses.exceptions.DocumentReadException;
import expenses.io.ClaimReader;
import expenses.io.PdfReader;
import expenses.io.ResultWriter;
import expenses.policy.PolicyEngine;
import expenses.service.ExpenseProcessingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ExceptionHandlingTest {
    @Test
    void reportsInvalidClaimAmount(@TempDir Path temp) throws IOException {
        Path csv = temp.resolve("claims.csv");
        Files.writeString(csv, """
                id,employee,submitted_date,amount_eur,description,document
                1,Ana,2026-12-01,invalid,Lunch,receipt.pdf
                """);

        var error = assertThrows(ClaimReadException.class, () -> new ClaimReader().read(csv));
        assertEquals(csv.toString(), error.getFileName());
        assertInstanceOf(NumberFormatException.class, error.getCause());
    }

    @Test
    void reportsMissingDocument(@TempDir Path temp) {
        Path pdf = temp.resolve("missing.pdf");
        var error = assertThrows(DocumentReadException.class, () -> new PdfReader().read(pdf));
        assertEquals(pdf.toString(), error.getDocumentName());
        assertInstanceOf(IOException.class, error.getCause());
    }

    @Test
    void continuesAfterAiFailure(@TempDir Path temp) throws Exception {
        var offline = new OfflineExpenseAnalyzer();
        var service = new ExpenseProcessingService(new ClaimReader(), new PdfReader(),
                (receipt, claim) -> {
                    if ("1".equals(claim.getId())) {
                        throw new AiServiceException(claim.getId(), new IOException("Timeout"));
                    }
                    return offline.analyze(receipt, claim);
                }, new PolicyEngine(PolicyConfig.load()), new ResultWriter());
        Path output = temp.resolve("results.csv");
        service.process(Path.of("data/input"), output);
        var rows = Files.readAllLines(output);
        assertTrue(rows.get(1).startsWith("1,other,22.00,MANUAL_REVIEW,"));
        assertTrue(rows.get(40).contains("APPROVED"));
    }
}
