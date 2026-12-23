package expenses.ai.implementations;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.MapperFeature;
import expenses.enums.Category;
import expenses.exceptions.ConfigurationException;
import expenses.model.ExtractedExpense;
import expenses.model.Receipt;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class GeminiPayload {
    private static final ObjectMapper JSON = JsonMapper.builder()
            .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            .enable(DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS)
            .enable(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_CREATOR_PROPERTIES)
            .build();

    private final String instructions = loadInstructions();

    private String loadInstructions() {
        try (var stream = GeminiPayload.class.getResourceAsStream("/prompts/expense-analysis.txt")) {
            if (stream == null) {
                throw new ConfigurationException("Missing expense analysis prompt.");
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        } catch (IOException e) {
            throw new ConfigurationException("Cannot read expense analysis prompt.", e);
        }
    }

    String request(Receipt receipt, String description) throws IOException {
        String data = JSON.writeValueAsString(Map.of("receipt", receipt.text(), "items", receipt.items(),
                "description", description));
        return JSON.writeValueAsString(Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", instructions))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", data)))),
                "generationConfig", Map.of("temperature", 0, "responseMimeType", "application/json",
                        "responseJsonSchema", schema())));
    }

    private static Map<String, Object> schema() {
        var properties = new LinkedHashMap<String, Object>();
        properties.put("categories", Map.of("type", "array", "items",
                Map.of("type", "string", "enum", Category.values())));
        for (var field : List.of("containsAlcohol", "personalExpense", "clearBusinessPurpose",
                "clientMeal", "publicTransport", "taxi", "conflictingEvidence")) {
            properties.put(field, Map.of("type", "boolean"));
        }
        properties.put("clientName", Map.of("type", "string"));
        properties.put("nights", Map.of("type", "integer"));
        return Map.of("type", "object", "properties", properties, "required", properties.keySet());
    }

    private record Response(List<Category> categories, boolean containsAlcohol, boolean personalExpense,
                            boolean clearBusinessPurpose, boolean clientMeal, boolean publicTransport,
                            boolean taxi, boolean conflictingEvidence, String clientName, int nights) {}

    ExtractedExpense parse(String body, int count, String description) throws IOException {
        JsonNode root = JSON.readTree(body);
        String text = root.at("/candidates/0/content/parts/0/text").asText("");
        var facts = JSON.readValue(text, Response.class);
        if (facts == null || facts.categories().size() != count || facts.categories().contains(null)
                || facts.nights() < 0 || (facts.publicTransport() && facts.taxi())) {
            throw new IOException("Inconsistent Gemini response");
        }
        String name = facts.clientName().strip();
        return ExtractedExpense.builder()
                .categories(List.copyOf(facts.categories()))
                .containsAlcohol(facts.containsAlcohol())
                .personalExpense(facts.personalExpense())
                .clearBusinessPurpose(facts.clearBusinessPurpose())
                .clientMeal(facts.clientMeal())
                .clientName(description.contains(name) ? name : "")
                .nights(facts.nights())
                .publicTransport(facts.publicTransport())
                .taxi(facts.taxi())
                .conflictingEvidence(facts.conflictingEvidence()).build();
    }
}
