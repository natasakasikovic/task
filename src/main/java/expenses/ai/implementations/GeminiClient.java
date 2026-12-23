package expenses.ai.implementations;

import expenses.exceptions.ConfigurationException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

final class GeminiClient {
    @FunctionalInterface
    interface Decoder<T> {
        T decode(String body) throws IOException;
    }

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final String apiKey;
    private final URI endpoint;
    private final long spacingMillis;
    private final int retries;
    private long nextRequest = System.nanoTime();

    GeminiClient(String apiKey, String model, int requestsPerMinute, int retries) {
        this(apiKey, URI.create("https://generativelanguage.googleapis.com/v1beta/models/" + model
                + ":generateContent"), 60_000L / requestsPerMinute + 1, retries);
    }

    GeminiClient(String apiKey, URI endpoint, long spacingMillis, int retries) {
        this.apiKey = apiKey;
        this.endpoint = endpoint;
        this.spacingMillis = spacingMillis;
        this.retries = retries;
    }

    <T> T generate(String body, Decoder<T> decoder) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(endpoint).timeout(Duration.ofSeconds(45))
                .header("x-goog-api-key", apiKey).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();

        for (int attempt = 0; ; attempt++) {
            waitForRequestSlot();
            try {
                var response = client.send(request, HttpResponse.BodyHandlers.ofString());
                checkStatus(response);
                return decoder.decode(response.body());
            } catch (IOException e) {
                if (attempt >= retries) {
                    throw e;
                }
                System.err.printf("Retrying Gemini request (%d/%d) after %s%n",
                        attempt + 1, retries, e.getClass().getSimpleName());
                defer(TimeUnit.SECONDS.toNanos(1L << attempt));
            }
        }
    }

    private void waitForRequestSlot() throws InterruptedException {
        TimeUnit.NANOSECONDS.sleep(nextRequest - System.nanoTime());
        nextRequest = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(spacingMillis);
    }

    private void checkStatus(HttpResponse<?> response) throws IOException {
        int status = response.statusCode();
        if (status == 200) {
            return;
        }
        if (status != 429 && status != 408 && status < 500) {
            throw new ConfigurationException("Gemini HTTP " + status + ". Check API key, model and request schema.");
        }
        response.headers().firstValue("Retry-After")
                .filter(value -> value.matches("[0-9]{1,6}"))
                .map(Long::parseLong)
                .ifPresent(seconds -> defer(TimeUnit.SECONDS.toNanos(seconds)));
        throw new IOException("Gemini HTTP " + status);
    }

    // Respect the longest of the rate limit, server delay and exponential backoff.
    private void defer(long nanos) {
        nextRequest = Math.max(nextRequest, System.nanoTime() + nanos);
    }
}
