/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - API Gateway.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.apigateway.auth.service;

import com.onibex.apigateway.auth.config.AuthConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class SoftAuthService {

    private static final Logger log = LoggerFactory.getLogger(SoftAuthService.class);
    private final AuthConfig authConfig;

    @Autowired
    public SoftAuthService(AuthConfig authConfig) {
        this.authConfig = authConfig;
    }

    public Boolean validateSoftToken(String token) {
        String expected = authConfig.getSoftauthtoken();
        if (expected == null || expected.isBlank()) {
            log.error("auth.softauthtoken is not configured; rejecting soft token request");
            return false;
        }
        if (token == null) {
            return false;
        }
        // Constant-time comparison to avoid leaking the token through response timing
        return MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8));
    }
}

