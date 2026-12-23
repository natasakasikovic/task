package expenses.config;

import expenses.exceptions.ConfigurationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class AppConfigTest {
    @Test
    void rejectsMissingOrBlankKey() {
        assertThrows(ConfigurationException.class, () -> new AppConfig(null, "model", 12, 2));
        assertThrows(ConfigurationException.class, () -> new AppConfig("   ", "model", 12, 2));
    }

    @Test
    void stripsWhitespaceFromKey() {
        assertEquals("test-key", new AppConfig(" test-key ", "model", 12, 2).getGeminiApiKey());
    }

    @Test
    void rejectsInvalidModel() {
        assertThrows(ConfigurationException.class, () -> new AppConfig("key", "bad/model", 12, 2));
    }

    @ParameterizedTest
    @CsvSource({"0,2", "601,2", "12,-1", "12,6"})
    void rejectsOutOfRangeSettings(int rpm, int retries) {
        assertThrows(ConfigurationException.class, () -> new AppConfig("key", "model", rpm, retries));
    }

    @ParameterizedTest
    @CsvSource({"1,0", "600,5"})
    void acceptsBoundaryValues(int rpm, int retries) {
        var config = new AppConfig("key", "model", rpm, retries);
        assertEquals(rpm, config.getRequestsPerMinute());
        assertEquals(retries, config.getRetries());
    }
}
