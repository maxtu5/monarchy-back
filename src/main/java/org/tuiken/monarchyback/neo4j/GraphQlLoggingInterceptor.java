package org.tuiken.monarchyback.neo4j;

import lombok.extern.slf4j.Slf4j;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Map;

@Slf4j
@Component
public class GraphQlLoggingInterceptor implements WebGraphQlInterceptor {

    @Override
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
        long startTime = System.currentTimeMillis();

        // Extract GraphQL details
        String document = request.getDocument();
        Map<String, Object> variables = request.getVariables();
        String operationName = request.getOperationName() != null ? request.getOperationName() : "UnnamedOperation";

        // Clean up the query string (replace consecutive spaces/newlines with a single space for flat logs)
        String cleanQuery = document.replaceAll("\\s+", " ").trim();

        return chain.next(request)
                .doOnEach(signal -> {
                    if (signal.isOnNext()) {
                        WebGraphQlResponse response = signal.get();
                        long duration = System.currentTimeMillis() - startTime;

                        boolean hasErrors = !response.getErrors().isEmpty();

                        if (hasErrors) {
                            log.error("GraphQL REQUEST [ERROR] | Operation: {} | Duration: {}ms | Query: {} | Variables: {} | Errors: {}",
                                    operationName, duration, cleanQuery, variables, response.getErrors());
                        } else {
                            log.info("GraphQL REQUEST [SUCCESS] | Operation: {} | Duration: {}ms | Query: {} | Variables: {}",
                                    operationName, duration, cleanQuery, variables);
                        }
                    }
                });
    }
}
