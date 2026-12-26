package com.prepai.config;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

public final class GroqConfig {

    public static final String DEFAULT_MODEL = "openai/gpt-oss-120b";
    private static final int DEFAULT_TIMEOUT_SECONDS = 45;
    public static final String PLACEHOLDER_KEY = "YOUR_GROQ_API_KEY_HERE";

    private static final String PROP_API_KEY = "groq.api.key";
    private static final String PROP_MODEL = "groq.model";
    private static final String PROP_TIMEOUT = "groq.timeout.seconds";
    private static final String ENV_KEY = "GROQ_API_KEY";

    private final String apiKey;
    private final String model;
    private final int timeoutSeconds;

    public GroqConfig(String apiKey, String model, int timeoutSeconds) {
        this.apiKey = sanitizeKey(apiKey);
        this.model = (model != null && !model.isBlank()) ? model.trim() : DEFAULT_MODEL;
        this.timeoutSeconds = (timeoutSeconds > 0) ? timeoutSeconds : DEFAULT_TIMEOUT_SECONDS;
    }

    public static GroqConfig load() {
        return load(
                System.getenv(),
                Path.of("config", "groq.properties"),
                Path.of(System.getProperty("user.home"), ".prepai", "groq.properties")
        );
    }

    private static GroqConfig load(Map<String, String> env, Path workingDirConfig, Path userHomeConfig) {
        String key = null;
        String model = null;
        int timeout = DEFAULT_TIMEOUT_SECONDS;

        if (env != null && env.containsKey(ENV_KEY)) {
            String envVal = env.get(ENV_KEY);
            if (isValidKey(envVal)) {
                key = envVal.trim();
            }
        }

        Properties workingProps = loadProps(workingDirConfig);
        Properties userProps = loadProps(userHomeConfig);

        if (key == null) {
            String propKey = workingProps.getProperty(PROP_API_KEY);
            if (isValidKey(propKey)) {
                key = propKey.trim();
            }
        }
        if (key == null) {
            String propKey = userProps.getProperty(PROP_API_KEY);
            if (isValidKey(propKey)) {
                key = propKey.trim();
            }
        }

        String propModel = workingProps.getProperty(PROP_MODEL);
        if (propModel == null || propModel.isBlank()) {
            propModel = userProps.getProperty(PROP_MODEL);
        }
        if (propModel != null && !propModel.isBlank()) {
            model = propModel.trim();
        }

        String propTimeout = workingProps.getProperty(PROP_TIMEOUT);
        if (propTimeout == null || propTimeout.isBlank()) {
            propTimeout = userProps.getProperty(PROP_TIMEOUT);
        }
        if (propTimeout != null && !propTimeout.isBlank()) {
            try {
                timeout = Integer.parseInt(propTimeout.trim());
            } catch (NumberFormatException ignored) {
                timeout = DEFAULT_TIMEOUT_SECONDS;
            }
        }

        return new GroqConfig(key, model, timeout);
    }

    private static Properties loadProps(Path path) {
        Properties props = new Properties();
        if (path != null && Files.isRegularFile(path)) {
            try (InputStream in = new FileInputStream(path.toFile())) {
                props.load(in);
            } catch (IOException ignored) {
            }
        }
        return props;
    }

    private static String sanitizeKey(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.endsWith(";")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1).trim();
        }
        if ((trimmed.startsWith("\"") && trimmed.endsWith("\""))
                || (trimmed.startsWith("'") && trimmed.endsWith("'"))) {
            if (trimmed.length() >= 2) {
                trimmed = trimmed.substring(1, trimmed.length() - 1).trim();
            }
        }
        if (trimmed.isEmpty() || PLACEHOLDER_KEY.equalsIgnoreCase(trimmed)) {
            return null;
        }
        return trimmed;
    }

    private static boolean isValidKey(String raw) {
        return sanitizeKey(raw) != null;
    }

    public static void saveWorkingDirConfig(String apiKey, String model) throws IOException {
        saveTo(Path.of("config", "groq.properties"), apiKey, model, DEFAULT_TIMEOUT_SECONDS);
    }

    private static void saveTo(Path path, String apiKey, String model, int timeoutSeconds) throws IOException {
        Objects.requireNonNull(path, "Config path cannot be null");
        Path parent = path.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        Properties props = loadProps(path);
        String cleanKey = sanitizeKey(apiKey);
        if (cleanKey != null) {
            props.setProperty(PROP_API_KEY, cleanKey);
        } else {
            props.remove(PROP_API_KEY);
        }
        String cleanModel = (model != null && !model.isBlank()) ? model.trim() : DEFAULT_MODEL;
        props.setProperty(PROP_MODEL, cleanModel);
        int safeTimeout = (timeoutSeconds > 0) ? timeoutSeconds : DEFAULT_TIMEOUT_SECONDS;
        props.setProperty(PROP_TIMEOUT, String.valueOf(safeTimeout));

        try (OutputStream out = new FileOutputStream(path.toFile())) {
            props.store(out, null);
        }
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isEmpty();
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getModel() {
        return model;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public String getMaskedApiKey() {
        if (!isConfigured()) {
            return "";
        }
        if (apiKey.length() <= 8) {
            return "********";
        }
        return apiKey.substring(0, 4) + "..." + apiKey.substring(apiKey.length() - 4);
    }
}
