package expenses.ai.implementations;

import expenses.ai.interfaces.ExpenseAnalyzer;
import expenses.exceptions.AiServiceException;
import expenses.model.Claim;
import expenses.model.ExpenseAnalysis;
import expenses.model.Receipt;

import java.io.IOException;

public final class GeminiExpenseAnalyzer implements ExpenseAnalyzer {
    private final GeminiClient client;
    private final GeminiPayload payload = new GeminiPayload();

    public GeminiExpenseAnalyzer(String apiKey, String model, int requestsPerMinute, int retries) {
        this(new GeminiClient(apiKey, model, requestsPerMinute, retries));
    }

    GeminiExpenseAnalyzer(GeminiClient client) {
        this.client = client;
    }

    @Override
    public ExpenseAnalysis analyze(Receipt receipt, Claim claim) throws InterruptedException {
        try {
            String description = claim.description();
            String body = payload.request(receipt, description);
            return client.generate(body, response -> payload.parse(response, receipt.items().size(), description));
        } catch (IOException e) {
            throw new AiServiceException(claim.id(), e);
        }
    }
}
