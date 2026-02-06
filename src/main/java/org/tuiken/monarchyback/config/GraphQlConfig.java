package org.tuiken.monarchyback.config;

import graphql.scalars.ExtendedScalars;
import lombok.RequiredArgsConstructor;
import org.dataloader.DataLoader;
import org.dataloader.DataLoaderRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;
import org.tuiken.monarchyback.neo4j.MonarchBatchService;

@Configuration
@RequiredArgsConstructor
public class GraphQlConfig {

    private final MonarchBatchService batchService;

    @Bean
    public RuntimeWiringConfigurer runtimeWiringConfigurer() {
        return wiringBuilder -> wiringBuilder.scalar(ExtendedScalars.Date);
    }

    @Bean
    public DataLoaderRegistry graphQlDataLoaderRegistry() {



        DataLoaderRegistry registry = new DataLoaderRegistry();

        registry.register("motherLoader",
                DataLoader.newMappedDataLoader(batchService::loadMothers));

        registry.register("fatherLoader",
                DataLoader.newMappedDataLoader(batchService::loadFathers));

        registry.register("childrenLoader",
                DataLoader.newMappedDataLoader(batchService::loadChildren));

        registry.register("reignsLoader",
                DataLoader.newMappedDataLoader(batchService::loadReigns));

        registry.register("predecessorLoader",
                DataLoader.newMappedDataLoader(batchService::loadPredecessor));

        registry.register("successorLoader",
                DataLoader.newMappedDataLoader(batchService::loadSuccessor));

        registry.register("monarchLoader",
                DataLoader.newMappedDataLoader(batchService::loadMonarch));

        return registry;
    }
}