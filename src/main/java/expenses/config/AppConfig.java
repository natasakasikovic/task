package expenses.config;

import expenses.exceptions.ConfigurationException;
import io.github.cdimascio.dotenv.Dotenv;
import io.github.cdimascio.dotenv.DotenvException;
import lombok.Getter;

@Getter
public class AppConfig {
    private static final String DEFAULT_MODEL = "gemini-flash-lite-latest";
    private static final int DEFAULT_RPM = 12;
    private static final int DEFAULT_RETRIES = 2;

    private final String geminiApiKey;
    private final String model;
    private final int requestsPerMinute;
    private final int retries;

    AppConfig(String apiKey, String model, int requestsPerMinute, int retries) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new ConfigurationException("GEMINI_API_KEY is required.");
        }
        if (model == null || !model.matches("[A-Za-z0-9._-]+")) {
            throw new ConfigurationException("Invalid GEMINI_MODEL.");
        }
        if (requestsPerMinute < 1 || requestsPerMinute > 600) {
            throw new ConfigurationException("REQUESTS_PER_MINUTE must be between 1 and 600");
        }
        if (retries < 0 || retries > 5) {
            throw new ConfigurationException("MAX_RETRIES must be between 0 and 5");
        }
        this.geminiApiKey = apiKey.strip();
        this.model = model;
        this.requestsPerMinute = requestsPerMinute;
        this.retries = retries;
    }

    public static AppConfig load() {
        try {
            Dotenv env = Dotenv.configure().ignoreIfMissing().load();
            return new AppConfig(
                    env.get("GEMINI_API_KEY"),
                    env.get("GEMINI_MODEL", DEFAULT_MODEL),
                    parseNumber(env, "REQUESTS_PER_MINUTE", DEFAULT_RPM),
                    parseNumber(env, "MAX_RETRIES", DEFAULT_RETRIES)
            );
        } catch (DotenvException e) {
            throw new ConfigurationException("Could not load .env. Check file format and permissions.", e);
        }
    }

    private static int parseNumber(Dotenv env, String name, int defaultValue) {
        String value = env.get(name);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new ConfigurationException(name + " must be an integer.", e);
        }
    }
}
