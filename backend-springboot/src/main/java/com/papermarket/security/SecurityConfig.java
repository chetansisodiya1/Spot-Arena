package com.papermarket.security;

import com.papermarket.common.ErrorCode;
import com.papermarket.configuration.AppProperties;
import com.papermarket.service.AuthService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AuthService authService,
                                                   SecurityErrorResponder errors, JwtDecoder jwtDecoder,
                                                   AppProperties properties) throws Exception {
        var devFilter = new DevAuthenticationFilter(properties);
        var provisioningFilter = new UserProvisioningFilter(authService, errors);

        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint(errors))
                        .accessDeniedHandler(accessDeniedHandler(errors)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/health", "/health/**", "/metrics", "/metrics/**", "/actuator/**", "/error")
                        .permitAll()
                        .requestMatchers("/api/v1/auth/google", "/api/v1/market/**", "/api/v1/payments/dodo/webhook")
                        .permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resource -> resource
                        .authenticationEntryPoint(authenticationEntryPoint(errors))
                        .accessDeniedHandler(accessDeniedHandler(errors))
                        .bearerTokenResolver(new DevAwareBearerTokenResolver(properties, new DefaultBearerTokenResolver()))
                        .jwt(jwt -> jwt
                                .decoder(jwtDecoder)
                                .jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .addFilterBefore(devFilter, BearerTokenAuthenticationFilter.class)
                .addFilterAfter(provisioningFilter, BearerTokenAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public JwtDecoder jwtDecoder(AppJwtService appJwtService) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(appJwtService.getKey()).build();
        List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();
        validators.add(JwtValidators.createDefaultWithIssuer(appJwtService.getIssuer()));
        validators.add(jwt -> {
            String subject = jwt.getSubject();
            return subject != null && !subject.isBlank()
                    ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(new OAuth2Error(
                            "invalid_token", "Missing subject", null));
        });
        validators.add(jwt -> jwt.getAudience().contains(appJwtService.getAudience())
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error(
                        "invalid_token", "Invalid audience", null)));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(validators));
        return decoder;
    }

    private AuthenticationEntryPoint authenticationEntryPoint(SecurityErrorResponder errors) {
        return (request, response, exception) -> {
            String header = request.getHeader("Authorization");
            String message;
            if (header == null || !header.startsWith("Bearer ")) {
                message = "Missing bearer token";
            } else {
                String detail = exception.getMessage();
                message = "Invalid token: " + (detail == null || detail.isBlank() ? "verification failed" : detail);
            }
            errors.write(request, response, 401, ErrorCode.UNAUTHENTICATED, message);
        };
    }

    private AccessDeniedHandler accessDeniedHandler(SecurityErrorResponder errors) {
        return (request, response, exception) ->
                errors.write(request, response, 403, ErrorCode.FORBIDDEN, "Forbidden");
    }

    private org.springframework.core.convert.converter.Converter<Jwt, ? extends AbstractAuthenticationToken>
    jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter scopes = new JwtGrantedAuthoritiesConverter();
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<GrantedAuthority> authorities = new ArrayList<>();
            Collection<GrantedAuthority> scoped = scopes.convert(jwt);
            if (scoped != null) {
                authorities.addAll(scoped);
            }
            authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
            return authorities;
        });
        return converter;
    }
}
