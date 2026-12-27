package com.notiflow.shared.web;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import java.util.Map;

import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;

@Configuration
public class OpenApiConfig {

    public static final String WIDGET_TOKEN = "WidgetToken";

    private static final String API_KEY = "ApiKey";
    private static final String SESSION_COOKIE = "SessionCookie";
    private static final String DESCRIPTION = """
            Sends notifications by email, Telegram, Discord and in-app inbox.

            Authenticate in one of three ways:
            - **X-API-Key** header: for the backend of a business. Click Authorize and enter the key.
            - **Session cookie**: for the dashboard, from `POST /api/v1/session`. Every POST, PUT and DELETE also \
            needs the value of the `XSRF-TOKEN` cookie in the `X-XSRF-TOKEN` header.
            - **Widget Bearer token**: for the inbox widget, from `POST /api/v1/widget-tokens`.

            All passwords, keys, tokens and credentials in the examples are fake.""";

    @Bean
    OpenAPI openApi() {
        Components components = new Components()
                .addSecuritySchemes(API_KEY, new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.HEADER).name("X-API-Key")
                        .description("The API key of the business"))
                .addSecuritySchemes(SESSION_COOKIE, new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.COOKIE).name("JSESSIONID")
                        .description("Set by the login. POST, PUT and DELETE also need the X-XSRF-TOKEN header"))
                .addSecuritySchemes(WIDGET_TOKEN, new SecurityScheme().type(SecurityScheme.Type.HTTP)
                        .scheme("bearer").bearerFormat("JWT")
                        .description("A widget token. It opens the inbox of one recipient"));
        ModelConverters.getInstance(true).read(Problem.class).forEach(components::addSchemas);
        return new OpenAPI()
                .info(new Info().title("Notiflow API").version("v1").description(DESCRIPTION))
                .components(components)
                .addSecurityItem(new SecurityRequirement().addList(API_KEY))
                .addSecurityItem(new SecurityRequirement().addList(SESSION_COOKIE));
    }

    @Bean
    OperationCustomizer errorResponses() {
        return (operation, method) -> {
            ErrorResponses errors = method.getMethodAnnotation(ErrorResponses.class);
            return errors == null ? operation : addErrors(operation, errors.value());
        };
    }

    public static Operation addErrors(Operation operation, int... statuses) {
        for (int status : statuses) {
            operation.getResponses().addApiResponse(String.valueOf(status), errorResponse(HttpStatus.valueOf(status)));
        }
        return operation;
    }

    private static ApiResponse errorResponse(HttpStatus status) {
        ApiResponse response = new ApiResponse().description(status.getReasonPhrase())
                .content(new Content().addMediaType(APPLICATION_PROBLEM_JSON_VALUE,
                        new MediaType().schema(new Schema<>().$ref("Problem"))));
        if (status == HttpStatus.TOO_MANY_REQUESTS) {
            response.addHeaderObject(HttpHeaders.RETRY_AFTER,
                    new Header().description("Seconds to wait").schema(new IntegerSchema()));
        }
        return response;
    }

    /** The JSON of a ProblemDetail. Only validation errors have the errors field. */
    record Problem(String title, int status, String detail, String instance, Map<String, String> errors) {
    }
}
