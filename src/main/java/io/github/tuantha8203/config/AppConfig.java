package io.github.tuantha8203.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class AppConfig {

    public static String dbUrl() {
        Map<String, String> env = new HashMap<>();
        try {
            for (String line : Files.readAllLines(Path.of(".env"))) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int equals = line.indexOf('=');
                env.put(line.substring(0, equals).trim(), line.substring(equals + 1).trim());
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Không đọc được file .env ở thư mục gốc project", e);
        }
        return "jdbc:postgresql://" + env.get("POSTGRES_HOST") + ":" + env.get("POSTGRES_PORT") + "/" + env.get("POSTGRES_DB") + "?user=" + env.get("POSTGRES_USER") + "&password=" + env.get("POSTGRES_PASSWORD");
    }
}