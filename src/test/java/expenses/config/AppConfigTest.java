package expenses.config;

import expenses.exceptions.ConfigurationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AppConfigTest {
    @Test
    void rejectsMissingOrBlankKey() {
        assertThrows(ConfigurationException.class, () -> new AppConfig(null, "model", "12", "2"));
        assertThrows(ConfigurationException.class, () -> new AppConfig("   ", "model", "12", "2"));
    }

    @Test
    void stripsWhitespaceFromKey() {
        assertEquals("test-key", new AppConfig(" test-key ", "model", "12", "2").getGeminiApiKey());
    }

    @Test
    void rejectsInvalidRate() {
        assertThrows(ConfigurationException.class, () -> new AppConfig("key", "model", "0", "2"));
    }
}
