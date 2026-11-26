/*
 * SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
 * Copyright (c) 2026 Onibex, LLC. All rights reserved.
 *
 * Part of Onibex OneConnect - API Gateway.
 * Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
 * Commercial licenses: contact@onibex.com - see LICENSE.md.
 */

package com.onibex.apigateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteLocator;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "auth.softauthtoken=test")
class GatewayRoutesTest {
    @Autowired RouteLocator routeLocator;

    @Test
    void routesFromApplicationYmlAreLoaded() {
        var ids = routeLocator.getRoutes().map(r -> r.getId()).collectList().block();
        assertThat(ids).contains("builder-versions", "builder", "logs", "metrics", "cwc", "auth", "metricsreporter", "logsreporter", "licensemanager", "sap-otel");
    }
}
