package com.example.library.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OpenApiConfigTest {

    @Test
    void testCustomOpenAPIContainsBearerAuth() {
        OpenApiConfig config = new OpenApiConfig();
        OpenAPI openAPI = config.customOpenAPI();

        assertNotNull(openAPI);

        // 验证 SecurityScheme
        SecurityScheme scheme = openAPI.getComponents().getSecuritySchemes().get("bearerAuth");
        assertNotNull(scheme);
        assertEquals(SecurityScheme.Type.HTTP, scheme.getType());
        assertEquals("bearer", scheme.getScheme());
        assertEquals("JWT", scheme.getBearerFormat());

        // 验证 SecurityRequirement
        boolean hasBearerRequirement = openAPI.getSecurity().stream()
                .map(SecurityRequirement::keySet)
                .anyMatch(keys -> keys.contains("bearerAuth"));
        assertTrue(hasBearerRequirement, "OpenAPI should include bearerAuth security requirement");
    }
}
