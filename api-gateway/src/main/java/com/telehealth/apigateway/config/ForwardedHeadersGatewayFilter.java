package com.telehealth.apigateway.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.*;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ForwardedHeadersGatewayFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String incomingHost = request.getHeader("Host");
        String effectiveHost = (incomingHost != null && !incomingHost.isBlank()) ? incomingHost : "api-gateway:8080";
        String effectiveProto = request.getScheme() != null ? request.getScheme() : "http";

        HttpServletRequestWrapper wrappedRequest = new HttpServletRequestWrapper(request) {
            @Override
            public String getHeader(String name) {
                if ("X-Original-Host".equalsIgnoreCase(name)) {
                    return effectiveHost;
                }
                if ("X-Original-Proto".equalsIgnoreCase(name)) {
                    return effectiveProto;
                }
                return super.getHeader(name);
            }

            @Override
            public Enumeration<String> getHeaders(String name) {
                if ("X-Original-Host".equalsIgnoreCase(name)) {
                    return Collections.enumeration(List.of(effectiveHost));
                }
                if ("X-Original-Proto".equalsIgnoreCase(name)) {
                    return Collections.enumeration(List.of(effectiveProto));
                }
                return super.getHeaders(name);
            }

            @Override
            public Enumeration<String> getHeaderNames() {
                Set<String> names = new LinkedHashSet<>(Collections.list(super.getHeaderNames()));
                names.add("X-Original-Host");
                names.add("X-Original-Proto");
                return Collections.enumeration(names);
            }
        };

        filterChain.doFilter(wrappedRequest, response);
    }
}