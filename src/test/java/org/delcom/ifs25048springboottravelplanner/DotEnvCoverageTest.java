package org.delcom.ifs25048springboottravelplanner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class DotEnvCoverageTest {
    @TempDir Path temp;

    @Test
    void missingFileAndEmptyFileAreSafe() throws IOException {
        assertDoesNotThrow(() -> DotEnv.load(temp.resolve("missing.env")));
        Path empty = Files.createFile(temp.resolve("empty.env"));
        assertDoesNotThrow(() -> DotEnv.load(empty));
    }

    @Test
    void parsesValidLinesAndPreservesExistingConfiguration() throws IOException {
        String prefix = "GE_TEST_" + UUID.randomUUID().toString().replace("-", "") + "_";
        String fresh = prefix + "FRESH";
        String existing = prefix + "EXISTING";
        String blank = prefix + "BLANK";
        String malformed = prefix + "INVALID";
        String environment = System.getenv().keySet().stream()
                .filter(k -> k.matches("[A-Za-z_][A-Za-z0-9_]*"))
                .findFirst().orElseThrow();
        String originalEnvironmentProperty = System.getProperty(environment);
        try {
            System.setProperty(existing, "original");
            Path file = temp.resolve("config.env");
            Files.writeString(file, String.join("\n",
                    "   ", "  # comment", malformed, "=invalid",
                    "  " + fresh + " = alpha=beta  ",
                    fresh + "=second-value",
                    existing + "=replacement",
                    blank + "=   ",
                    environment + "=must-not-override-environment"), StandardCharsets.UTF_8);
            DotEnv.load(file);
            assertEquals("alpha=beta", System.getProperty(fresh));
            assertEquals("original", System.getProperty(existing));
            assertEquals("", System.getProperty(blank));
            assertNull(System.getProperty(malformed));
            assertEquals(originalEnvironmentProperty, System.getProperty(environment));
        } finally {
            for (String k : new String[]{fresh, existing, blank, malformed}) {
                System.clearProperty(k);
            }
            if (originalEnvironmentProperty == null) System.clearProperty(environment);
            else System.setProperty(environment, originalEnvironmentProperty);
        }
    }

    @Test
    void wrapsIoFailureWhenPathIsDirectory() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> DotEnv.load(temp));
        assertEquals("Unable to load environment configuration.", error.getMessage());
        assertInstanceOf(IOException.class, error.getCause());
    }
}
