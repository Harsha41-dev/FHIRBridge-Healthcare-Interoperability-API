package com.fhirbridge.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fhirbridge.entity.Role;
import com.fhirbridge.fhir.OperationOutcomeFactory;
import com.fhirbridge.service.RateLimitService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class IntegrationClientRateLimitFilter extends OncePerRequestFilter {

    private static final String FHIR_PATH_PREFIX = "/fhir/";

    private final RateLimitService rateLimitService;
    private final ObjectMapper objectMapper;

    public IntegrationClientRateLimitFilter(RateLimitService rateLimitService, ObjectMapper objectMapper) {
        this.rateLimitService = rateLimitService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (!isFhirRequest(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!isAuthenticatedIntegrationClient(authentication)) {
            filterChain.doFilter(request, response);
            return;
        }

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        if (rateLimitService.tryConsume(userDetails.getId())) {
            filterChain.doFilter(request, response);
            return;
        }

        writeRateLimitResponse(response);
    }

    private boolean isFhirRequest(HttpServletRequest request) {
        String requestPath = request.getRequestURI();
        String contextPath = request.getContextPath();

        if (!contextPath.isBlank() && requestPath.startsWith(contextPath)) {
            requestPath = requestPath.substring(contextPath.length());
        }

        return requestPath.startsWith(FHIR_PATH_PREFIX);
    }

    private boolean isAuthenticatedIntegrationClient(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        if (!(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
            return false;
        }

        return userDetails.getRole() == Role.INTEGRATION_CLIENT;
    }

    private void writeRateLimitResponse(HttpServletResponse response) throws IOException {
        response.setStatus(429);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader("Retry-After", String.valueOf(rateLimitService.getRetryAfterSeconds()));
        objectMapper.writeValue(
                response.getOutputStream(),
                OperationOutcomeFactory.singleIssue("throttled", "Rate limit exceeded")
        );
    }
}
