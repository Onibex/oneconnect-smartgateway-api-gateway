/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - API Gateway.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.apigateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Applies to every route:
 * - drops the identity headers (username, roles) a client could send, so downstream services only
 *   ever see the values SecurityFilter sets after validating the JWT;
 * - adds browser security headers (HSTS, CSP, X-Frame-Options, ...) to every response.
 */
@Component
public class SecurityHeadersFilter implements GlobalFilter, Ordered {

    static final String USERNAME_HEADER = "username";
    static final String ROLES_HEADER = "roles";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerWebExchange sanitized = exchange.mutate()
                .request(exchange.getRequest().mutate()
                        .headers(headers -> {
                            headers.remove(USERNAME_HEADER);
                            headers.remove(ROLES_HEADER);
                        })
                        .build())
                .build();

        sanitized.getResponse().beforeCommit(() -> {
            HttpHeaders headers = sanitized.getResponse().getHeaders();
            headers.set("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
            headers.set("X-Content-Type-Options", "nosniff");
            headers.set("X-Frame-Options", "DENY");
            headers.set("Referrer-Policy", "no-referrer");
            headers.set("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'");
            headers.set("Permissions-Policy", "geolocation=(), microphone=(), camera=()");
            return Mono.empty();
        });

        return chain.filter(sanitized);
    }

    @Override
    public int getOrder() {
        // Before any route filter, so SecurityFilter's headers are added after the client's are removed
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
