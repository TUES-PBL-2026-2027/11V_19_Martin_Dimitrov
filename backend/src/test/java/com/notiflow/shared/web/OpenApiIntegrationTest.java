package com.notiflow.shared.web;

import com.notiflow.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class OpenApiIntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    JsonMapper json;
    @Autowired
    RequestMappingHandlerMapping requestMappingHandlerMapping;

    JsonNode api;

    @BeforeEach
    void readApi() throws Exception {
        api = json.readTree(mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    @Test
    void swaggerUiIsPublic() throws Exception {
        mvc.perform(get("/swagger-ui.html")).andExpect(redirectedUrl("/swagger-ui/index.html"));
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs/swagger-config")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs.yaml")).andExpect(status().isOk());
    }

    @Test
    void documentsTheThreeWaysToAuthenticate() {
        JsonNode schemes = api.at("/components/securitySchemes");

        assertThat(schemes.at("/ApiKey/in").asString()).isEqualTo("header");
        assertThat(schemes.at("/ApiKey/name").asString()).isEqualTo("X-API-Key");
        assertThat(schemes.at("/SessionCookie/in").asString()).isEqualTo("cookie");
        assertThat(schemes.at("/WidgetToken/scheme").asString()).isEqualTo("bearer");
        assertThat(securityOf(api)).containsExactly("ApiKey", "SessionCookie");
        assertThat(securityOf(operation("/api/v1/widget/inbox", "get"))).containsExactly("WidgetToken");
        assertThat(operation("/api/v1/businesses", "post").get("security")).isEmpty();
        assertThat(operation("/api/v1/session", "post").get("security")).isEmpty();
    }

    @Test
    void everyEndpointHasASummaryAndErrorResponses() {
        Set<String> endpoints = requestMappingHandlerMapping.getHandlerMethods().keySet().stream()
                .flatMap(mapping -> mapping.getPatternValues().stream())
                .filter(path -> path.startsWith("/api/"))
                .collect(Collectors.toSet());
        assertThat(api.get("paths").propertyNames()).containsAll(endpoints).contains("/api/v1/session");

        api.get("paths").properties().forEach(path -> path.getValue().properties().forEach(operation -> {
            assertThat(operation.getValue().path("summary").asString("")).as(path.getKey()).isNotBlank();
            assertThat(operation.getValue().at("/responses").propertyNames()).as(path.getKey())
                    .anyMatch(status -> status.startsWith("4"));
        }));
    }

    @Test
    void documentsTheIdempotencyKeyAndTheRateLimit() {
        JsonNode send = operation("/api/v1/notifications", "post");

        assertThat(send.get("parameters")).singleElement().satisfies(header -> {
            assertThat(header.get("name").asString()).isEqualTo("Idempotency-Key");
            assertThat(header.get("in").asString()).isEqualTo("header");
            assertThat(header.get("required").asBoolean()).isTrue();
        });
        assertThat(send.at("/responses/429/headers").has("Retry-After")).isTrue();
        assertThat(send.at("/responses/429/content/application~1problem+json/schema/$ref").asString())
                .isEqualTo("#/components/schemas/Problem");
        assertThat(api.at("/components/schemas/Problem/properties").has("detail")).isTrue();
    }

    @Test
    void marksSecretExamplesAsFake() {
        Map<String, List<String>> secrets = Map.of(
                "RegistrationRequest", List.of("password", "inviteCode"),
                "RegistrationResponse", List.of("apiKey"),
                "ApiKeyResponse", List.of("apiKey"),
                "ChannelRequest", List.of("credential", "gmailAppPassword"),
                "TokenResponse", List.of("token"));

        secrets.forEach((schema, fields) -> fields.forEach(field -> {
            JsonNode property = api.at("/components/schemas/%s/properties/%s".formatted(schema, field));
            assertThat(property.path("example").asString("")).as(schema).contains("FAKE");
            assertThat(property.path("description").asString("")).as(schema).contains("fake");
        }));
    }

    private JsonNode operation(String path, String method) {
        return api.get("paths").get(path).get(method);
    }

    private static List<String> securityOf(JsonNode node) {
        return node.get("security").valueStream().flatMap(item -> item.propertyNames().stream()).toList();
    }
}
