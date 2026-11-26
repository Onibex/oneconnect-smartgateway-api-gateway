/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - API Gateway.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.apigateway.filter;

import com.onibex.apigateway.auth.config.SecurityConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.support.ipresolver.RemoteAddressResolver;
import org.springframework.cloud.gateway.support.ipresolver.XForwardedRemoteAddressResolver;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fixed-window rate limit per client IP on the authentication endpoints (brute force / credential stuffing).
 * Counters live in memory, so the effective limit is per gateway replica.
 */
@Component
public class LoginRateLimitFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(LoginRateLimitFilter.class);
    private static final int CLEANUP_THRESHOLD = 10_000;

    private final SecurityConfig securityConfig;
    // Trust only the X-Forwarded-For entry appended by our ingress (the rightmost one)
    private final RemoteAddressResolver ipResolver = XForwardedRemoteAddressResolver.maxTrustedIndex(1);
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public LoginRateLimitFilter(SecurityConfig securityConfig) {
        this.securityConfig = securityConfig;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (exchange.getRequest().getMethod() != HttpMethod.POST || !securityConfig.getRateLimitedPaths().contains(path)) {
            return chain.filter(exchange);
        }

        String clientIp = resolveClientIp(exchange);
        long now = System.currentTimeMillis();
        long windowMs = securityConfig.getRateLimitWindowSeconds() * 1000;
        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.values().removeIf(w -> now - w.start >= windowMs);
        }

        Window window = windows.compute(clientIp + "|" + path, (key, current) ->
                current == null || now - current.start >= windowMs ? new Window(now) : current.increment());

        if (window.count > securityConfig.getRateLimitMaxRequests()) {
            long retryAfterSeconds = Math.max(1, (window.start + windowMs - now) / 1000);
            log.warn("Rate limit exceeded: ip={} path={} count={}", clientIp, path, window.count);
            exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
            exchange.getResponse().getHeaders().set("Retry-After", String.valueOf(retryAfterSeconds));
            return exchange.getResponse().setComplete();
        }
        return chain.filter(exchange);
    }

    private String resolveClientIp(ServerWebExchange exchange) {
        InetSocketAddress address = ipResolver.resolve(exchange);
        if (address == null) {
            return "unknown";
        }
        return address.getAddress() != null ? address.getAddress().getHostAddress() : address.getHostString();
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }

    private static final class Window {
        private final long start;
        private final int count;

        private Window(long start) {
            this(start, 1);
        }

        private Window(long start, int count) {
            this.start = start;
            this.count = count;
        }

        private Window increment() {
            return new Window(start, count + 1);
        }
    }
}
