package expenses.config;

import expenses.exceptions.ConfigurationException;
import io.github.cdimascio.dotenv.Dotenv;
import io.github.cdimascio.dotenv.DotenvException;
import lombok.Getter;

@Getter
public class AppConfig {
    private final String geminiApiKey;
    private final String model;
    private final int requestsPerMinute;
    private final int retries;

    public AppConfig() {
        this(load());
    }

    private AppConfig(Dotenv env) {
        this(env.get("GEMINI_API_KEY"),
              env.get("GEMINI_MODEL", "gemini-flash-lite-latest"),
              env.get("REQUESTS_PER_MINUTE", "12"),
              env.get("MAX_RETRIES", "2"));
    }

    AppConfig(String apiKey, String model, String rpm, String retries) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new ConfigurationException("GEMINI_API_KEY is required.");
        }
        if (!model.matches("[A-Za-z0-9._-]+")) {
            throw new ConfigurationException("Invalid GEMINI_MODEL.");
        }
        this.geminiApiKey = apiKey.strip();
        this.model = model;
        this.requestsPerMinute = number("REQUESTS_PER_MINUTE", rpm, 1, 600);
        this.retries = number("MAX_RETRIES", retries, 0, 5);
    }

    private static int number(String name, String value, int min, int max) {
        String message = name + " must be between " + min + " and " + max;

        if (value == null || !value.matches("[0-9]{1,3}")) {
            throw new ConfigurationException(message);
        }

        int parsed = Integer.parseInt(value);

        if (parsed < min || parsed > max) {
            throw new ConfigurationException(message);
        }

        return parsed;
    }

    private static Dotenv load() {
        try {
            return Dotenv.configure().ignoreIfMissing().load();
        } catch (DotenvException e) {
            throw new ConfigurationException("Could not load .env. Check file format and permissions.", e);
        }
    }
}
