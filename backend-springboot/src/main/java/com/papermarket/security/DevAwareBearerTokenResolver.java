package com.papermarket.security;

import com.papermarket.configuration.AppProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;

public class DevAwareBearerTokenResolver implements BearerTokenResolver {
    private final AppProperties properties;
    private final BearerTokenResolver delegate;

    public DevAwareBearerTokenResolver(AppProperties properties, BearerTokenResolver delegate) {
        this.properties = properties;
        this.delegate = delegate;
    }

    @Override
    public String resolve(HttpServletRequest request) {
        if ("development".equals(properties.getNodeEnv()) && properties.getAuth().isDevBypass()) {
            return null;
        }
        return delegate.resolve(request);
    }
}
