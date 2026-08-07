package org.tuiken.monarchyback.config;

import graphql.scalars.ExtendedScalars;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.BatchLoaderRegistry;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;
import org.tuiken.monarchyback.model.nodes.MonarchNode;
import org.tuiken.monarchyback.model.nodes.ReignNode;
import org.tuiken.monarchyback.neo4j.MonarchBatchService;

import java.util.List;

@Configuration
public class GraphQlConfig {

    @Bean
    public RuntimeWiringConfigurer runtimeWiringConfigurer() {
        return wiringBuilder -> wiringBuilder.scalar(ExtendedScalars.Date);
    }

    @Autowired
    @SuppressWarnings("unchecked") // Suppresses warning for the List generic cast in batch loaders
    public void configureDataLoaders(BatchLoaderRegistry registry, MonarchBatchService batchService) {

        registry.forTypePair(String.class, MonarchNode.class)
                .withName("motherLoader")
                .registerMappedBatchLoader((keys, env) -> batchService.loadMothers(keys));

        registry.forTypePair(String.class, MonarchNode.class)
                .withName("fatherLoader")
                .registerMappedBatchLoader((keys, env) -> batchService.loadFathers(keys));

        // By explicitly casting the target return map, Java's compiler is satisfied
        registry.forTypePair(String.class, (Class<List<MonarchNode>>) (Class<?>) List.class)
                .withName("childrenLoader")
                .registerMappedBatchLoader((keys, env) -> batchService.loadChildren(keys));

        registry.forTypePair(String.class, (Class<List<ReignNode>>) (Class<?>) List.class)
                .withName("reignsLoader")
                .registerMappedBatchLoader((keys, env) -> batchService.loadReigns(keys));

        registry.forTypePair(String.class, ReignNode.class)
                .withName("predecessorLoader")
                .registerMappedBatchLoader((keys, env) -> batchService.loadPredecessor(keys));

        registry.forTypePair(String.class, ReignNode.class)
                .withName("successorLoader")
                .registerMappedBatchLoader((keys, env) -> batchService.loadSuccessor(keys));

        registry.forTypePair(String.class, MonarchNode.class)
                .withName("monarchLoader")
                .registerMappedBatchLoader((keys, env) -> batchService.loadMonarch(keys));
    }
}