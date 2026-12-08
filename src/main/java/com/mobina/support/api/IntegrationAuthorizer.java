package com.mobina.support.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Authorises incoming integration calls (e.g. call ingestion from a PBX or
 * MOBINA connector).
 * <p>
 * Currently a static API-key check; this is the seam to plug in OAuth/JWT or
 * vendor-specific auth without touching the controllers.
 */
@Component
public class IntegrationAuthorizer {

    private final String expectedKey;

    public IntegrationAuthorizer(@Value("${support.integration.api-key:dev-secret-key}") String expectedKey) {
        this.expectedKey = expectedKey;
    }

    public boolean isAuthorised(String providedKey) {
        if (expectedKey == null || expectedKey.isBlank()) {
            return false;
        }
        return expectedKey.equals(providedKey);
    }
}
