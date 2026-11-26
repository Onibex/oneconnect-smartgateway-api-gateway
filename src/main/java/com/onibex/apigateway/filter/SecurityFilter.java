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
import com.onibex.apigateway.auth.response.TokenValidationResponse;
import com.onibex.apigateway.auth.service.AuthService;
import com.onibex.apigateway.auth.utils.JwtUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import java.net.URISyntaxException;

@Component
public class SecurityFilter extends AbstractGatewayFilterFactory<SecurityFilter.Config> {

    private final AuthService authService;
    private final JwtUtils jwtUtils;
    private final AuthConfig config;
    Logger log = LoggerFactory.getLogger(SecurityFilter.class);

    @Autowired
    public SecurityFilter(AuthService authService, JwtUtils jwtUtils, AuthConfig config) {
        super(Config.class);
        this.authService = authService;
        this.jwtUtils = jwtUtils;
        this.config = config;
    }


    private TokenValidationResponse verifyToken(ServerWebExchange exchange){
        String tokenFromHeaders = jwtUtils.parseJwt(exchange);
        if(tokenFromHeaders!=null){
            try {
                TokenValidationResponse tokenValidationResponse = authService.validateToken(tokenFromHeaders);
                if(tokenValidationResponse!=null){
                    return tokenValidationResponse;
                }
            } catch (URISyntaxException e) {
                e.printStackTrace();
            }
        }
        return null;
    }


    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            TokenValidationResponse tokenValidationResponse = verifyToken(exchange);
            if(tokenValidationResponse==null){
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }
            return chain.filter(
                    exchange.mutate().request(
                                    exchange.getRequest().mutate()
                                            .header("username",tokenValidationResponse.getUsername())
                                            .header("roles",tokenValidationResponse.getRoles().toString())
                                            .build())
                            .build());
        };
    }

    public static class Config {
        // Put the configuration properties if needed
    }
}