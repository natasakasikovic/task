package expenses.config;

import expenses.exceptions.ConfigurationException;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Properties;

public record PolicyConfig(BigDecimal meal, BigDecimal clientMeal, BigDecimal night, BigDecimal purchase) {
    public PolicyConfig {
        requirePositive("meal", meal);
        requirePositive("clientMeal", clientMeal);
        requirePositive("night", night);
        requirePositive("purchase", purchase);
    }

    public static PolicyConfig load() {
        var limits = new Properties();
        try (var stream = PolicyConfig.class.getResourceAsStream("/policy.properties")) {
            if (stream == null) {
                throw new ConfigurationException("Missing policy.properties");
            }
            limits.load(stream);
            return new PolicyConfig(limit(limits, "meal"), limit(limits, "clientMeal"),
                    limit(limits, "night"), limit(limits, "purchase"));
        } catch (IOException | IllegalArgumentException e) {
            throw new ConfigurationException("Invalid policy.properties", e);
        }
    }

    private static BigDecimal limit(Properties limits, String key) {
        return new BigDecimal(limits.getProperty(key, ""));
    }

    private static void requirePositive(String key, BigDecimal value) {
        if (value == null || value.signum() <= 0) {
            throw new ConfigurationException("Invalid limit for " + key);
        }
    }
}
