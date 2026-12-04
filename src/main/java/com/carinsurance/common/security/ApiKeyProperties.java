package com.carinsurance.common.security;

import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * @param clients the SHA-256 hashes (hex) of each client's active API keys, by client name. A client can have several
 *     keys so they can be rotated without downtime, or none, which locks it out.
 */
@Validated
@ConfigurationProperties("api-key")
public record ApiKeyProperties(
        @DefaultValue
        Map<String, List<@Pattern(regexp = "[0-9a-fA-F]{64}", message = "must be a SHA-256 hash in hex") String>>
                clients) {}
