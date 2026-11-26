/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - API Gateway.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.apigateway.auth.provider;

import com.onibex.apigateway.auth.config.AuthConfig;
import com.onibex.apigateway.auth.request.TokenValidationRequest;
import com.onibex.apigateway.auth.response.TokenValidationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;

@Component
public class AuthProvider {

    private static final Logger log = LoggerFactory.getLogger(AuthProvider.class);


    private final RestTemplate restTemplate;
    private final AuthConfig authConfig;
    @Autowired
    public AuthProvider(AuthConfig authConfig) {
        this.restTemplate = new RestTemplate();
        this.authConfig = authConfig;
    }

    /** Returns null when auth rejects the token (invalid, expired or revoked) so the gateway answers 401. */
    public TokenValidationResponse validateTokenRequest(String token) throws URISyntaxException {
        try {
            URI uri = new URI(authConfig.getUrl());
            TokenValidationRequest request = new TokenValidationRequest(token);
            ResponseEntity<TokenValidationResponse> response =
                    restTemplate.postForEntity(uri, request, TokenValidationResponse.class);
            TokenValidationResponse body = response.getBody();
            return body != null && body.getUsername() != null ? body : null;
        }catch (Exception e){
            // 401 from auth also lands here (RestTemplate throws on 4xx)
            log.info("Failure in token verification");
            return null;
        }
    }

}

