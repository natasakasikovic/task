package expenses;

import expenses.config.PolicyConfig;
import expenses.ai.implementations.OfflineExpenseAnalyzer;
import expenses.io.ClaimReader;
import expenses.io.PdfReader;
import expenses.io.ResultWriter;
import expenses.policy.PolicyEngine;
import expenses.service.ExpenseProcessingService;
import org.apache.commons.csv.CSVFormat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExpenseProcessingServiceTest {
    @Test
    void processesAllSampleDocumentsWithoutNetwork(@TempDir Path temp) throws Exception {
        var service = new ExpenseProcessingService(new ClaimReader(), new PdfReader(),
                new OfflineExpenseAnalyzer(), new PolicyEngine(PolicyConfig.load()), new ResultWriter());
        Path output = temp.resolve("results.csv");
        service.process(Path.of("data/input"), output);

        try (var csv = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build()
                .parse(Files.newBufferedReader(output))) {
            assertEquals(List.of("id", "category", "amount_eur", "decision", "reasoning"), csv.getHeaderNames());
            var rows = csv.getRecords();
            assertEquals(40, rows.size());
            for (int i = 0; i < rows.size(); i++) {
                var row = rows.get(i);
                assertEquals(String.valueOf(i + 1), row.get("id"));
                assertTrue(row.get("amount_eur").matches("-?[0-9]+[.][0-9]{2}"));
                assertFalse(row.get("reasoning").isBlank());
                assertNotEquals("0.00", row.get("amount_eur"));
            }
            for (int id : List.of(8, 21, 23, 25)) {
                assertTrue(rows.get(id - 1).get("reasoning").contains("duplicate"));
            }
            assertEquals("10.00", rows.get(12).get("amount_eur"));
            assertEquals("REJECTED", rows.get(12).get("decision"));
            assertEquals("APPROVED", rows.get(16).get("decision"));
            assertEquals("REJECTED", rows.get(21).get("decision"));
            assertEquals("equipment", rows.get(29).get("category"));
        }
    }

    @Test
    void skipsMissingDocumentAndContinues(@TempDir Path temp) throws Exception {
        Files.createDirectory(temp.resolve("documents"));
        Files.copy(Path.of("data/input/documents/document_761.pdf"), temp.resolve("documents/item.pdf"));
        Files.writeString(temp.resolve("claims.csv"), """
                id,employee,submitted_date,amount_eur,description,document
                1,Ana,2026-12-01,10.00,Lunch,missing.pdf
                2,Ana,2026-12-01,22.00,Lunch,item.pdf
                """);
        Path output = temp.resolve("results.csv");
        new ExpenseProcessingService(new ClaimReader(), new PdfReader(), new OfflineExpenseAnalyzer(),
                new PolicyEngine(PolicyConfig.load()), new ResultWriter()).process(temp, output);
        var rows = Files.readAllLines(output);
        assertTrue(rows.get(1).contains("MANUAL_REVIEW"));
        assertTrue(rows.get(2).contains("REJECTED"));
    }
}
