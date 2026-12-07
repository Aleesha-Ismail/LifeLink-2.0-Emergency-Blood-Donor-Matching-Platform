package com.lifelink.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.List;
import java.util.Locale;

/**
 * Internationalisation configuration.
 *
 * <p>The user's locale is resolved from the {@code Accept-Language} request
 * header. English ({@code en}) is the default; Urdu ({@code ur}) is also
 * supported. Message bundles live in {@code src/main/resources} as
 * {@code messages.properties} and {@code messages_ur.properties} and are also
 * exposed to the frontend through {@code GET /api/i18n/messages}.</p>
 */
@Configuration
public class LocaleConfig {

    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver();
        resolver.setDefaultLocale(Locale.ENGLISH);
        resolver.setSupportedLocales(List.of(Locale.ENGLISH, Locale.forLanguageTag("ur")));
        return resolver;
    }
}
