package com.lifelink.support;

import com.lifelink.config.AppProperties;

import java.util.List;

/**
 * Builds real {@link AppProperties} instances for unit tests.
 */
public final class TestProperties {

    /** Valid base64-encoded 256+ bit HS256 key. */
    public static final String SECRET =
            "TGlmZUxpbmstMi4wLUVtZXJnZW5jeS1CbG9vZC1Eb25vci1NYXRjaGluZy1QbGF0Zm9ybS1KV1QtU2lnbmluZy1LZXktMjU2Yml0LXNlY3JldC1tYXRlcmlhbA==";

    private TestProperties() {
    }

    public static AppProperties defaults() {
        return new AppProperties(
                new AppProperties.Jwt(SECRET, 900_000, 7),
                new AppProperties.Cors(List.of("http://localhost:8080")),
                new AppProperties.RateLimit(true, 10, 60),
                new AppProperties.Notifications(false, "no-reply@lifelink.test", false),
                new AppProperties.Matching(50, 500),
                new AppProperties.Donor(90));
    }
}
