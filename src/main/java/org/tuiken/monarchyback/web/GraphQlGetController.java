package org.tuiken.monarchyback.web;

import graphql.ExecutionInput;
import graphql.ExecutionResult;
import graphql.GraphQLContext;
import lombok.RequiredArgsConstructor;
import org.dataloader.DataLoaderRegistry;
import org.springframework.graphql.execution.BatchLoaderRegistry;
import org.springframework.graphql.execution.GraphQlSource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/graphqlget")
@RequiredArgsConstructor
public class GraphQlGetController {

    private final GraphQlSource graphQlSource;
    private final BatchLoaderRegistry batchLoaderRegistry;

    @GetMapping
    public Map<String, Object> executeGet(@RequestParam String query) {

        // 1. Create registry
        DataLoaderRegistry registry = new DataLoaderRegistry();

        // 2. Create GraphQL Java context (NOT Spring's)
        GraphQLContext context = GraphQLContext.newContext().build();

        // 3. Register DataLoaders
        batchLoaderRegistry.registerDataLoaders(registry, context);

        // 4. Build execution input using the correct overload
        ExecutionInput executionInput = ExecutionInput.newExecutionInput()
                .query(query)
                .dataLoaderRegistry(registry)
                .context(context)
                .build();

        // 5. Execute
        ExecutionResult result = graphQlSource.graphQl().execute(executionInput);

        return result.toSpecification();
    }
}
