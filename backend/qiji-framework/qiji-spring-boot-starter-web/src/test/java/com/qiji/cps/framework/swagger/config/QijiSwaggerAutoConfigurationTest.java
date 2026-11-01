package com.qiji.cps.framework.swagger.config;

import org.junit.jupiter.api.Test;
import org.springdoc.core.models.GroupedOpenApi;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class QijiSwaggerAutoConfigurationTest {

    @Test
    void buildsSinglePathGroupedOpenApi() {
        GroupedOpenApi api = QijiSwaggerAutoConfiguration.buildGroupedOpenApi("ai");

        assertEquals("ai", api.getGroup());
        List<String> paths = api.getPathsToMatch();
        assertNotNull(paths);
        assertEquals(List.of("/admin-api/ai/**", "/app-api/ai/**"), paths);
    }

    @Test
    void buildsMultiPathGroupedOpenApiForCps() {
        GroupedOpenApi api = QijiSwaggerAutoConfiguration.buildGroupedOpenApi("cps", "cps", "cpx", "/openapi");

        assertEquals("cps", api.getGroup());
        List<String> paths = api.getPathsToMatch();
        assertNotNull(paths);
        assertEquals(List.of(
                "/admin-api/cps/**",
                "/app-api/cps/**",
                "/admin-api/cpx/**",
                "/app-api/cpx/**",
                "/openapi/**"
        ), paths);
    }

    @Test
    void buildsAllGroupedOpenApiWithoutDoubleSlashes() {
        GroupedOpenApi api = QijiSwaggerAutoConfiguration.buildGroupedOpenApi("0-全部接口", "");

        assertEquals("0-全部接口", api.getGroup());
        List<String> paths = api.getPathsToMatch();
        assertNotNull(paths);
        assertEquals(List.of("/admin-api/**", "/app-api/**", "/openapi/**"), paths);

        GroupedOpenApi allApi = QijiSwaggerAutoConfiguration.buildGroupedOpenApi("all", "");
        assertEquals("all", allApi.getGroup());
        assertEquals(List.of("/admin-api/**", "/app-api/**", "/openapi/**"), allApi.getPathsToMatch());
    }

}
