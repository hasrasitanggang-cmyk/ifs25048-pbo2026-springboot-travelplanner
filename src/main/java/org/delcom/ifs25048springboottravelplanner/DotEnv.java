package org.delcom.ifs25048springboottravelplanner;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class DotEnv {

    private DotEnv() {
    }

    public static void load() {
        load(Path.of(".env"));
    }

    public static void load(Path path) {
        if (!Files.exists(path)) {
            return;
        }

        try {
            for (String line : Files.readAllLines(
                    path, StandardCharsets.UTF_8)) {

                String value = line.trim();

                if (value.isEmpty() || value.startsWith("#")) {
                    continue;
                }

                int separator = value.indexOf('=');

                if (separator <= 0) {
                    continue;
                }

                String key = value.substring(0, separator).trim();

                String content = value.substring(separator + 1).trim();

                if (System.getenv(key) == null
                        && System.getProperty(key) == null) {
                    System.setProperty(key, content);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to load environment configuration.", e);
        }
    }
}
