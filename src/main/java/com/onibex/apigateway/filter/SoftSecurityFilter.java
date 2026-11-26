/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - API Gateway.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.apigateway.filter;

import com.onibex.apigateway.auth.service.SoftAuthService;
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
public class SoftSecurityFilter extends AbstractGatewayFilterFactory<SoftSecurityFilter.Config> {

    private final SoftAuthService softAuthService;
    private final JwtUtils jwtUtils;
    Logger log = LoggerFactory.getLogger(SoftSecurityFilter.class);

    @Autowired
    public SoftSecurityFilter(SoftAuthService softAuthService, JwtUtils jwtUtils, JwtUtils jwtUtils1) {
        super(Config.class);
        this.softAuthService = softAuthService;
        this.jwtUtils = jwtUtils1;
    }


    private Boolean verifyToken(ServerWebExchange exchange){
        String tokenFromHeaders = jwtUtils.parseJwt(exchange);
        if(tokenFromHeaders!=null){
            return softAuthService.validateSoftToken(tokenFromHeaders);
        }
        return false;
    }


    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            Boolean tokenVerification = verifyToken(exchange);
            if(tokenVerification==false){
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }
            return chain.filter(exchange);
        };
    }

    public static class Config {
        // Put the configuration properties if needed
    }
}