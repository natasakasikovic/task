package expenses.service;

import expenses.ai.interfaces.ExpenseAnalyzer;
import expenses.enums.Category;
import expenses.enums.Decision;
import expenses.exceptions.AiServiceException;
import expenses.io.ClaimReader;
import expenses.io.ReceiptReader;
import expenses.io.ResultWriter;
import expenses.model.Claim;
import expenses.model.ExpenseResult;
import expenses.model.Receipt;
import expenses.policy.PolicyEngine;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public class ExpenseProcessingService {
    private final ClaimReader claimReader;
    private final ReceiptReader receiptReader;
    private final ExpenseAnalyzer analyzer;
    private final PolicyEngine policyEngine;
    private final ResultWriter resultWriter;

    public void process(Path inputDirectory, Path outputFile) throws InterruptedException {
        List<Claim> claims = claimReader.read(inputDirectory.resolve("claims.csv"));
        var batch = new ReceiptBatch(claims, inputDirectory.resolve("documents"), receiptReader);
        List<ExpenseResult> results = new ArrayList<>(claims.size());

        for (Claim claim : claims) {
            var result = processClaim(claim, batch);
            results.add(result);
            System.out.printf("[%d/%d] Claim %s: %s%n", results.size(), claims.size(), claim.getId(), result.getDecision());
        }
        resultWriter.write(outputFile, results);
    }

    private ExpenseResult processClaim(Claim claim, ReceiptBatch batch) throws InterruptedException {
        var document = batch.find(claim);
        if (document.isEmpty()) {
            return review(claim, BigDecimal.ZERO,
                    "Document unreadable. Verify the original amount and items (0.00 is a placeholder).");
        }
        Receipt receipt = document.get();
        if (!receipt.reconciles()) {
            return review(claim, receipt.total(), "Verify line items against the printed total.");
        }

        try {
            var facts = analyzer.analyze(receipt, claim);
            return policyEngine.evaluate(claim, receipt, facts, batch.isDuplicate(receipt));
        } catch (AiServiceException e) {
            System.err.println(e.getMessage() + " (" + e.getCause().getClass().getSimpleName() + ")");
            return review(claim, receipt.total(), "AI analysis failed. Check category, business purpose and receipt items.");
        }
    }

    private ExpenseResult review(Claim claim, BigDecimal total, String reason) {
        return new ExpenseResult(claim.getId(), Category.OTHER, total, Decision.MANUAL_REVIEW, reason);
    }
}
