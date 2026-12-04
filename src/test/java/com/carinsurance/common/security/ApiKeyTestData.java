package com.carinsurance.common.security;

/** API keys whose hashes are configured in {@code src/test/resources/config/application.yml}. */
public final class ApiKeyTestData {

    public static final String HEADER = "X-API-Key";
    public static final String KEY = "test-api-key";
    /** Second active key of the same client, as during a rotation. */
    public static final String NEXT_KEY = "test-next-api-key";

    private ApiKeyTestData() {}
}
