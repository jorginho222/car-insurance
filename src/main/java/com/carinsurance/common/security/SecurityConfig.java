package com.carinsurance.common.security;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/** Requires an API key on the report endpoints. Every other endpoint is open. */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(ApiKeyProperties.class)
@SecurityScheme(
        name = SecurityConfig.API_KEY_SCHEME,
        type = SecuritySchemeType.APIKEY,
        in = SecuritySchemeIn.HEADER,
        paramName = ApiKeyAuthenticationFilter.HEADER)
public class SecurityConfig {

    /** Name of the API key scheme in the OpenAPI document. */
    public static final String API_KEY_SCHEME = "apiKey";

    static final String REPORTS_READ = "reports:read";

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ApiKeyProperties properties,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        return http
                // No cookies or sessions, so there is nothing for a CSRF attack to reuse.
                .csrf(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new ApiKeyAuthenticationFilter(properties), AnonymousAuthenticationFilter.class)
                // Any method, not only GET: Spring MVC also answers HEAD with the GET handler.
                .authorizeHttpRequests(
                        requests -> requests.requestMatchers("/api/v1/quotations/all", "/api/v1/policies/all")
                                .hasAuthority(REPORTS_READ)
                                .anyRequest()
                                .permitAll())
                .exceptionHandling(handling -> handling.authenticationEntryPoint(entryPoint(exceptionResolver)))
                .build();
    }

    /** Lets {@code GlobalExceptionHandler} write the 401, so it has the same format as the other errors. */
    private static AuthenticationEntryPoint entryPoint(HandlerExceptionResolver exceptionResolver) {
        return (request, response, ex) -> {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "ApiKey");
            exceptionResolver.resolveException(request, response, null, ex);
        };
    }
}
