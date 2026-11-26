/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - API Gateway.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.apigateway.filter;

import com.onibex.apigateway.auth.config.AuthConfig;
import com.onibex.apigateway.auth.config.CorsConfiguration;
import com.onibex.apigateway.auth.config.SecurityConfig;
import com.onibex.apigateway.auth.service.SoftAuthService;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class GatewayHardeningTest {

    private static final String LOGIN = "/auth/api/v1/auth/signin";

    private SecurityConfig securityConfig() {
        SecurityConfig config = new SecurityConfig();
        config.setCorsAllowedOrigins(List.of("https://onibex.cloud"));
        config.setRateLimitedPaths(List.of(LOGIN));
        config.setRateLimitMaxRequests(3);
        config.setRateLimitWindowSeconds(60);
        return config;
    }

    @Test
    void rateLimitBlocksAfterMaxRequestsPerIp() {
        LoginRateLimitFilter filter = new LoginRateLimitFilter(securityConfig());
        GatewayFilterChain chain = exchange -> Mono.empty();

        for (int i = 0; i < 3; i++) {
            MockServerWebExchange ok = MockServerWebExchange.from(
                    MockServerHttpRequest.post(LOGIN).header("X-Forwarded-For", "10.0.0.1"));
            filter.filter(ok, chain).block();
            assertNull(ok.getResponse().getStatusCode());
        }

        MockServerWebExchange blocked = MockServerWebExchange.from(
                MockServerHttpRequest.post(LOGIN).header("X-Forwarded-For", "10.0.0.1"));
        filter.filter(blocked, chain).block();
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, blocked.getResponse().getStatusCode());
        assertNotNull(blocked.getResponse().getHeaders().getFirst("Retry-After"));

        MockServerWebExchange otherIp = MockServerWebExchange.from(
                MockServerHttpRequest.post(LOGIN).header("X-Forwarded-For", "10.0.0.2"));
        filter.filter(otherIp, chain).block();
        assertNull(otherIp.getResponse().getStatusCode());
    }

    @Test
    void rateLimitIgnoresOtherPathsAndMethods() {
        LoginRateLimitFilter filter = new LoginRateLimitFilter(securityConfig());
        GatewayFilterChain chain = exchange -> Mono.empty();
        for (int i = 0; i < 10; i++) {
            MockServerWebExchange get = MockServerWebExchange.from(MockServerHttpRequest.get(LOGIN));
            filter.filter(get, chain).block();
            assertNull(get.getResponse().getStatusCode());
        }
    }

    @Test
    void corsEchoesAllowlistedOriginOnly() {
        var cors = new CorsConfiguration(securityConfig()).corsFilter();

        MockServerWebExchange allowed = MockServerWebExchange.from(
                MockServerHttpRequest.options("https://apigateway.onibex.co/builder/x").header(HttpHeaders.ORIGIN, "https://onibex.cloud")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"));
        cors.filter(allowed, e -> Mono.empty()).block();
        assertEquals("https://onibex.cloud", allowed.getResponse().getHeaders().getAccessControlAllowOrigin());

        MockServerWebExchange denied = MockServerWebExchange.from(
                MockServerHttpRequest.options("https://apigateway.onibex.co/builder/x").header(HttpHeaders.ORIGIN, "https://evil.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"));
        cors.filter(denied, e -> Mono.empty()).block();
        assertEquals(HttpStatus.FORBIDDEN, denied.getResponse().getStatusCode());
        assertNull(denied.getResponse().getHeaders().getAccessControlAllowOrigin());
    }

    @Test
    void securityHeadersFilterStripsIdentityHeadersAndAddsResponseHeaders() {
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/auth/api/v1/personaldetails")
                        .header("username", "attacker@x.com").header("roles", "[ROLE_ADMIN]"));

        new SecurityHeadersFilter().filter(exchange, e -> {
            forwarded.set(e);
            return e.getResponse().setComplete();
        }).block();

        assertNull(forwarded.get().getRequest().getHeaders().getFirst("username"));
        assertNull(forwarded.get().getRequest().getHeaders().getFirst("roles"));
        HttpHeaders response = exchange.getResponse().getHeaders();
        assertEquals("DENY", response.getFirst("X-Frame-Options"));
        assertNotNull(response.getFirst("Strict-Transport-Security"));
        assertNotNull(response.getFirst("Content-Security-Policy"));
    }

    @Test
    void softTokenRejectsWhenNotConfigured() {
        AuthConfig authConfig = new AuthConfig();
        SoftAuthService service = new SoftAuthService(authConfig);
        assertFalse(service.validateSoftToken(""));
        authConfig.setSoftauthtoken("s3cr3t");
        assertTrue(service.validateSoftToken("s3cr3t"));
        assertFalse(service.validateSoftToken("token"));
        assertFalse(service.validateSoftToken(null));
    }
}
