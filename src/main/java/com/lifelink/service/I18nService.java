package com.lifelink.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Serves the message bundles to the frontend so the static pages can switch
 * between English and Urdu without a build step.
 */
@Service
public class I18nService {

    private static final Map<String, String> SUPPORTED = Map.of(
            "en", "messages.properties",
            "ur", "messages_ur.properties");

    private final Map<String, Map<String, String>> bundles = new LinkedHashMap<>();

    public I18nService() {
        SUPPORTED.forEach((lang, file) -> bundles.put(lang, load(file)));
    }

    public Map<String, String> messages(String lang) {
        String normalized = lang == null ? "en" : lang.toLowerCase(Locale.ROOT);
        return bundles.getOrDefault(normalized, bundles.get("en"));
    }

    public Map<String, Map<String, String>> all() {
        return bundles;
    }

    private Map<String, String> load(String classpathFile) {
        Properties properties = new Properties();
        try (Reader reader = new InputStreamReader(
                new ClassPathResource(classpathFile).getInputStream(), StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot load message bundle " + classpathFile, ex);
        }
        Map<String, String> messages = new LinkedHashMap<>();
        properties.stringPropertyNames().stream().sorted()
                .forEach(key -> messages.put(key, properties.getProperty(key)));
        return messages;
    }
}
