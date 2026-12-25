package com.hovispace.javacommons.springtesting.config;

import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The parts of the OpenAPI document that springdoc cannot read from the controllers: who may call, and what errors look
 * like. Operations refer to the shared error responses by name, e.g. {@code @ApiResponse(ref = OpenApiConfiguration.NOT_FOUND)}.
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {

    public static final String BAD_REQUEST = "BadRequest";
    public static final String UNAUTHORIZED = "Unauthorized";
    public static final String FORBIDDEN = "Forbidden";
    public static final String NOT_FOUND = "NotFound";
    public static final String CONFLICT = "Conflict";

    private static final String BEARER_TOKEN = "bearerToken";
    private static final String PROBLEM = "Problem";
    private static final String RESPONSES = "#/components/responses/";

    @Bean
    public OpenAPI employeeApi() {
        return new OpenAPI()
                .info(
                        new Info()
                                .title("Employee API")
                                .version("1")
                                .description(
                                        "Create, read, change and delete employees. The errors listed here have an RFC 9457 body."))
                // Relative, so that the document does not depend on the host that serves it
                .servers(List.of(new Server().url("/")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_TOKEN))
                .components(new Components()
                        .addSecuritySchemes(
                                BEARER_TOKEN,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Token of the configured issuer. Reading needs the role "
                                                + SecurityConfiguration.EMPLOYEE_READER + ", writing "
                                                + SecurityConfiguration.EMPLOYEE_WRITER + "."))
                        .addSchemas(PROBLEM, problemSchema())
                        .addResponses(BAD_REQUEST, problem("A parameter or the request body is invalid."))
                        .addResponses(UNAUTHORIZED, problem("The bearer token is missing or invalid."))
                        .addResponses(FORBIDDEN, problem("The token lacks the role for this operation."))
                        .addResponses(NOT_FOUND, problem("There is no employee with this id."))
                        .addResponses(
                                CONFLICT, problem("Somebody else changed the employee. Load it again and retry.")));
    }

    /** These three can happen on every operation, so no controller method has to repeat them. */
    @Bean
    public OperationCustomizer commonErrorResponses() {
        return (operation, handlerMethod) -> {
            operation
                    .getResponses()
                    .addApiResponse("400", new ApiResponse().$ref(RESPONSES + BAD_REQUEST))
                    .addApiResponse("401", new ApiResponse().$ref(RESPONSES + UNAUTHORIZED))
                    .addApiResponse("403", new ApiResponse().$ref(RESPONSES + FORBIDDEN));
            return operation;
        };
    }

    private static ApiResponse problem(String description) {
        return new ApiResponse()
                .description(description)
                .content(new Content()
                        .addMediaType(
                                APPLICATION_PROBLEM_JSON_VALUE, new MediaType().schema(new Schema<>().$ref(PROBLEM))));
    }

    private static Schema<?> problemSchema() {
        return new ObjectSchema()
                .description("Problem details (RFC 9457)")
                .addProperty("type", new StringSchema().format("uri").description("Absent means about:blank"))
                .addProperty("title", new StringSchema())
                .addProperty("status", new IntegerSchema())
                .addProperty("detail", new StringSchema())
                .addProperty("instance", new StringSchema().format("uri-reference"))
                .addProperty(
                        "errors",
                        new ArraySchema()
                                .description("Only for an invalid request body: one entry per invalid field")
                                .items(new ObjectSchema()
                                        .addProperty("field", new StringSchema())
                                        .addProperty("message", new StringSchema())))
                .required(List.of("title", "status"));
    }
}
