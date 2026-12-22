package com.hovispace.javacommons.springgraphql.configuration;

import com.hovispace.javacommons.springgraphql.service.InvalidArgumentException;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;

/**
 * Maps bad client input to {@code BAD_REQUEST} errors that name the argument. Every other exception is left
 * unresolved, so Spring for GraphQL returns an opaque {@code INTERNAL_ERROR} and logs the details.
 */
@Component
public class GraphQlExceptionResolver extends DataFetcherExceptionResolverAdapter {

    @Override
    protected List<GraphQLError> resolveToMultipleErrors(Throwable ex, DataFetchingEnvironment env) {
        if (ex instanceof InvalidArgumentException invalid) {
            return List.of(badRequest(invalid.getMessage(), invalid.getArgumentName(), env));
        }
        if (ex instanceof ConstraintViolationException violations) {
            List<GraphQLError> errors = new ArrayList<>();
            for (ConstraintViolation<?> violation : violations.getConstraintViolations()) {
                String name = argumentName(violation.getPropertyPath());
                errors.add(badRequest("Invalid argument '" + name + "': " + violation.getMessage(), name, env));
            }
            return errors;
        }
        return null;
    }

    private static GraphQLError badRequest(String message, String argument, DataFetchingEnvironment env) {
        return GraphqlErrorBuilder.newError(env)
                .errorType(ErrorType.BAD_REQUEST)
                .message(message)
                .extensions(Map.of("argument", argument))
                .build();
    }

    private static String argumentName(Path path) {
        String name = "unknown";
        for (Path.Node node : path) {
            name = node.getName();
        }
        return name;
    }
}
