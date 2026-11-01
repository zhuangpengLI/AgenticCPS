package com.qiji.cps.module.cps.framework.web.config;

import org.junit.jupiter.api.Test;
import org.springdoc.core.models.GroupedOpenApi;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class CpsWebConfigurationTest {

    @Test
    void registersCpsGroupedOpenApiWithFullCoverage() {
        CpsWebConfiguration configuration = new CpsWebConfiguration();
        GroupedOpenApi api = configuration.cpsGroupedOpenApi();

        assertNotNull(api);
        assertEquals("cps", api.getGroup());
        assertEquals(List.of(
                "/admin-api/cps/**",
                "/app-api/cps/**",
                "/admin-api/cpx/**",
                "/app-api/cpx/**",
                "/openapi/**"
        ), api.getPathsToMatch());
    }

}
