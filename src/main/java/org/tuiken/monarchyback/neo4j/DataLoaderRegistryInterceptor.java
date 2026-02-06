package org.tuiken.monarchyback.neo4j;

import lombok.RequiredArgsConstructor;
import org.dataloader.DataLoaderRegistry;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class DataLoaderRegistryInterceptor implements WebGraphQlInterceptor {

    private final DataLoaderRegistry registry;

    @Override
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {

        // Create a fresh registry per request
        DataLoaderRegistry perRequest = new DataLoaderRegistry();

        registry.getDataLoadersMap().forEach(perRequest::register);

        request.configureExecutionInput((executionInput, builder) ->
                builder.dataLoaderRegistry(perRequest).build()
        );

        return chain.next(request);
    }
}