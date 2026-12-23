package expenses.ai.implementations;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import expenses.enums.Category;
import expenses.io.ReceiptParser;
import expenses.model.Claim;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class GeminiExpenseAnalyzerTest {
    private static final String VALID = """
            {"categories":["MEAL"],"containsAlcohol":false,"personalExpense":false,
             "clearBusinessPurpose":true,"clientMeal":true,"clientName":"Example",
             "nights":0,"publicTransport":false,"taxi":false,"conflictingEvidence":false}
            """;

    private String envelope(String text) throws IOException {
        var content = Map.of("parts", List.of(Map.of("text", text)));
        return new ObjectMapper().writeValueAsString(Map.of("candidates", List.of(Map.of("content", content))));
    }

    @Test
    void rejectsMissingEvidenceAndInventedNames() throws Exception {
        var payload = new GeminiPayload();
        assertThrows(IOException.class, () -> payload.parse("{}", 1, "Lunch"));
        assertThrows(IOException.class, () -> payload.parse(envelope("{}"), 1, "Lunch"));
        assertThrows(IOException.class, () -> payload.parse(envelope(VALID), 2, "Lunch"));
        assertEquals("", payload.parse(envelope(VALID), 1, "Lunch").getClientName());
    }

    @Test
    void retriesTransientErrorsAndKeepsEmployeeOutOfRequest() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var attempts = new AtomicInteger();
        var requests = new java.util.concurrent.CopyOnWriteArrayList<String>();
        server.createContext("/", exchange -> {
            try (exchange) {
                requests.add(new String(exchange.getRequestBody().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                int status = switch (attempts.incrementAndGet()) {
                    case 1 -> 429;
                    case 2 -> 503;
                    default -> 200;
                };
                var body = envelope(VALID).getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        try {
            var uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
            var analyzer = new GeminiExpenseAnalyzer(new GeminiClient("test-key", uri, 1, 2));
            var claim = Claim.builder().description("Lunch with Example").employee("PrivateEmployee").build();
            var receipt = new ReceiptParser().parse("Pasta 1 10.00 10.00\nTOTAL 10.00 EUR", "a.pdf");
            var result = analyzer.analyze(receipt, claim);
            assertEquals(List.of(Category.MEAL), result.getCategories());
            assertEquals("Example", result.getClientName());
            assertEquals(3, attempts.get());
            var request = new ObjectMapper().readTree(requests.get(0));
            assertTrue(request.at("/systemInstruction/parts/0/text").asText().contains("Extract evidence"));
            assertTrue(request.at("/contents/0/parts/0/text").asText().contains("Lunch with Example"));
            assertEquals("application/json", request.at("/generationConfig/responseMimeType").asText());
            assertTrue(requests.stream().noneMatch(body -> body.contains("PrivateEmployee") || body.contains("test-key")));
        } finally {
            server.stop(0);
        }
    }
}
