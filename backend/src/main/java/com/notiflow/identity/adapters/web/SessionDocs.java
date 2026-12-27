package com.notiflow.identity.adapters.web;

import com.notiflow.shared.web.OpenApiConfig;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

import static org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED_VALUE;

/** Login and logout are security filters, so springdoc cannot find them. */
@Configuration
class SessionDocs {

    @Bean
    OpenApiCustomizer sessionEndpoints() {
        return api -> api.path(SecurityConfig.SESSION_PATH, new PathItem()
                .post(OpenApiConfig.addErrors(operation("Log in to the dashboard and get a session cookie")
                        .description("Needs the X-XSRF-TOKEN header. Too many failed attempts are answered with 429.")
                        .requestBody(loginForm()), 401, 403, 429))
                .delete(OpenApiConfig.addErrors(operation("Log out of the dashboard"), 403)));
    }

    private static Operation operation(String summary) {
        return new Operation().addTagsItem("Session").summary(summary).security(List.of())
                .description("Needs the X-XSRF-TOKEN header.")
                .responses(new ApiResponses().addApiResponse("204", new ApiResponse().description("No Content")));
    }

    private static RequestBody loginForm() {
        var form = new ObjectSchema()
                .addProperty(SecurityConfig.EMAIL_PARAMETER, new StringSchema().example("owner@example.com"))
                .addProperty("password", new StringSchema().format("password").example(FakeExamples.PASSWORD)
                        .description(FakeExamples.NOTE))
                .required(List.of(SecurityConfig.EMAIL_PARAMETER, "password"));
        return new RequestBody().required(true).content(new Content()
                .addMediaType(APPLICATION_FORM_URLENCODED_VALUE, new MediaType().schema(form)));
    }
}
