package com.carinsurance.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates the client whose API key is in the {@code X-API-Key} header. A missing or unknown key leaves the request
 * anonymous, so it is only rejected by the endpoints that require an authority.
 */
class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    static final String HEADER = "X-API-Key";

    private static final Logger log = LoggerFactory.getLogger(ApiKeyAuthenticationFilter.class);

    private final List<ClientKey> keys;

    ApiKeyAuthenticationFilter(ApiKeyProperties properties) {
        this.keys = properties.clients().entrySet().stream()
                .flatMap(client -> client.getValue().stream()
                        .map(hash ->
                                new ClientKey(client.getKey(), HexFormat.of().parseHex(hash))))
                .toList();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String key = request.getHeader(HEADER);
        if (key != null) {
            findClient(key).ifPresent(client -> {
                log.info("API key client '{}': {} {}", client, request.getMethod(), request.getRequestURI());
                authenticate(client);
            });
        }
        chain.doFilter(request, response);
    }

    private Optional<String> findClient(String key) {
        byte[] hash = sha256(key);
        return keys.stream()
                .filter(candidate -> MessageDigest.isEqual(candidate.hash(), hash))
                .map(ClientKey::client)
                .findFirst();
    }

    private static void authenticate(String client) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new PreAuthenticatedAuthenticationToken(
                client, null, AuthorityUtils.createAuthorityList(SecurityConfig.REPORTS_READ)));
        SecurityContextHolder.setContext(context);
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex); // every Java platform provides SHA-256
        }
    }

    private record ClientKey(String client, byte[] hash) {}
}
