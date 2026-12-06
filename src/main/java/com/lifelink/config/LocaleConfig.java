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
 * <p>The user's locale is resolved from the {@code Accept-Language} request header.
 * English ({@code en}) is the default and the only other supported locale is
 * Urdu ({@code ur}). Message bundles live in {@code src/main/resources} as
 * {@code messages.properties} and {@code messages_ur.properties}.</p>
 */
@Configuration
public class LocaleConfig {

    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver();
        resolver.setDefaultLocale(Locale.ENGLISH);
        resolver.setSupportedLocales(List.of(Locale.ENGLISH, new Locale("ur")));
        return resolver;
    }
}