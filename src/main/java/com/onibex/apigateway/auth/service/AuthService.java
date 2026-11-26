/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - API Gateway.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.apigateway.auth.service;

import com.onibex.apigateway.auth.provider.AuthProvider;
import com.onibex.apigateway.auth.response.TokenValidationResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.net.URISyntaxException;

@Service
public class AuthService {

    private final AuthProvider authProvider;
    //it was anotated as lazy because the globalfilter makes a ciclicalreference
    @Autowired
    public AuthService(AuthProvider authProvider) {
        this.authProvider = authProvider;
    }

    public TokenValidationResponse validateToken(String token) throws URISyntaxException {
        return authProvider.validateTokenRequest(token);
    }

}
