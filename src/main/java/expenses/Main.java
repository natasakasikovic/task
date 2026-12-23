package expenses;

import expenses.ai.implementations.OfflineExpenseAnalyzer;
import expenses.ai.implementations.GeminiExpenseAnalyzer;
import expenses.ai.interfaces.ExpenseAnalyzer;
import expenses.config.AppConfig;
import expenses.config.PolicyConfig;
import expenses.exceptions.ExpenseProcessingException;
import expenses.io.ClaimReader;
import expenses.io.PdfReader;
import expenses.io.ResultWriter;
import expenses.policy.PolicyEngine;
import expenses.service.ExpenseProcessingService;

import java.nio.file.Path;

public class Main {
    public static void main(String[] args) {
        try {
            boolean offline = isOffline(args);
            ExpenseAnalyzer analyzer = offline ? new OfflineExpenseAnalyzer() : gemini();
            var service = new ExpenseProcessingService(new ClaimReader(), new PdfReader(),
                    analyzer, new PolicyEngine(PolicyConfig.load()), new ResultWriter());
            Path output = Path.of("data/output", offline ? "results-offline.csv" : "results.csv");

            service.process(Path.of("data/input"), output);
            System.out.println("Saved " + output);
        } catch (ExpenseProcessingException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Processing interrupted.");
            System.exit(1);
        }
    }

    private static boolean isOffline(String[] args) {
        if (args.length == 0) {
            return false;
        }
        if (args.length == 1 && args[0].equals("--offline")) {
            System.out.println("Offline check: keyword classification only, no Gemini calls.");
            return true;
        }
        throw new ExpenseProcessingException("Usage: Main [--offline]");
    }

    private static ExpenseAnalyzer gemini() {
        var config = AppConfig.load();
        return new GeminiExpenseAnalyzer(config.getGeminiApiKey(), config.getModel(),
                config.getRequestsPerMinute(), config.getRetries());
    }
}
