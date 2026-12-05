package com.papermarket.security;

import com.papermarket.common.AppError;
import com.papermarket.common.ErrorCode;
import com.papermarket.dto.Views;
import com.papermarket.service.AuthService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class UserProvisioningFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(UserProvisioningFilter.class);

    private final AuthService authService;
    private final SecurityErrorResponder errors;

    public UserProvisioningFilter(AuthService authService, SecurityErrorResponder errors) {
        this.authService = authService;
        this.errors = errors;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            chain.doFilter(request, response);
            return;
        }

        if (isPublic(request)) {
            chain.doFilter(request, response);
            return;
        }

        try {
            Claims claims;
            if (authentication.getPrincipal() instanceof Claims c) {
                claims = c;
            } else if (authentication.getPrincipal() instanceof Jwt jwt) {
                claims = fromJwt(jwt);
            } else {
                chain.doFilter(request, response);
                return;
            }

            Views.UserView user = authService.findOrCreate(claims);
            request.setAttribute(SecurityAttributes.USER_ATTR, user);
            chain.doFilter(request, response);
        } catch (AppError e) {
            errors.write(request, response, e.getStatus(), e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("User provisioning failed", e);
            errors.write(request, response, 500, ErrorCode.INTERNAL_ERROR, "Internal server error");
        }
    }

    private boolean isPublic(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.equals("/health") || path.startsWith("/health/")
                || path.equals("/metrics") || path.startsWith("/metrics/")
                || path.startsWith("/actuator/")
                || path.startsWith("/api/v1/market/")
                || path.equals("/api/v1/auth/google")
                || path.equals("/api/v1/payments/dodo/webhook")
                || path.equals("/error");
    }

    private Claims fromJwt(Jwt jwt) {
        return new Claims(
                jwt.getSubject(),
                jwt.getClaimAsString("email"),
                jwt.getClaimAsString("name"),
                jwt.getClaimAsString("picture"),
                Boolean.TRUE.equals(jwt.getClaim("email_verified")));
    }


}
