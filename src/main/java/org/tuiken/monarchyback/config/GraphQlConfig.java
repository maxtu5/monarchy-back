package org.tuiken.monarchyback.config;

import com.github.benmanes.caffeine.cache.Cache;
import graphql.scalars.ExtendedScalars;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.BatchLoaderRegistry;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;
import org.tuiken.monarchyback.model.nodes.MonarchNode;
import org.tuiken.monarchyback.model.nodes.ReignNode;
import org.tuiken.monarchyback.neo4j.MonarchBatchService;
import org.tuiken.monarchyback.neo4j.MonarchCacheManager;
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.function.Function;

@Configuration
@Slf4j
public class GraphQlConfig {

    @Bean
    public RuntimeWiringConfigurer runtimeWiringConfigurer() {
        return wiringBuilder -> wiringBuilder.scalar(ExtendedScalars.Date);
    }

    @Autowired
    @SuppressWarnings("unchecked")
    public void configureDataLoaders(
            BatchLoaderRegistry registry,
            MonarchBatchService batchService,
            MonarchCacheManager cacheManager
    ) {

        // MOTHER
        registry.forTypePair(String.class, MonarchNode.class)
                .withName("motherLoader")
                .registerMappedBatchLoader((keys, env) ->
                        loadWithCache(keys, cacheManager.motherCache, batchService::loadMothers)
                );

        // FATHER
        registry.forTypePair(String.class, MonarchNode.class)
                .withName("fatherLoader")
                .registerMappedBatchLoader((keys, env) ->
                        loadWithCache(keys, cacheManager.fatherCache, batchService::loadFathers)
                );

        // CHILDREN (List<MonarchNode>)
        registry.forTypePair(String.class, (Class<List<MonarchNode>>) (Class<?>) List.class)
                .withName("childrenLoader")
                .registerMappedBatchLoader((keys, env) ->
                        loadWithCache(keys, cacheManager.childrenCache, batchService::loadChildren)
                );

        // REIGNS (List<ReignNode>)
        registry.forTypePair(String.class, (Class<List<ReignNode>>) (Class<?>) List.class)
                .withName("reignsLoader")
                .registerMappedBatchLoader((keys, env) ->
                        loadWithCache(keys, cacheManager.reignsCache, batchService::loadReigns)
                );

        // PREDECESSOR (ReignNode)
        registry.forTypePair(String.class, ReignNode.class)
                .withName("predecessorLoader")
                .registerMappedBatchLoader((keys, env) ->
                        loadWithCache(keys, cacheManager.predecessorCache, batchService::loadPredecessor)
                );

        // SUCCESSOR (ReignNode)
        registry.forTypePair(String.class, ReignNode.class)
                .withName("successorLoader")
                .registerMappedBatchLoader((keys, env) ->
                        loadWithCache(keys, cacheManager.successorCache, batchService::loadSuccessor)
                );

        // MONARCH IN REIGN (MonarchNode)
        registry.forTypePair(String.class, MonarchNode.class)
                .withName("monarchLoader")
                .registerMappedBatchLoader((keys, env) ->
                        loadWithCache(keys, cacheManager.monarchCache, batchService::loadMonarch)
                );
    }

    private <T> Mono<Map<String, T>> loadWithCache(
            Set<String> keys,
            Cache<String, T> cache,
            Function<Set<String>, Mono<Map<String, T>>> dbLoader
    ) {
        Map<String, T> cached = new HashMap<>();
        Set<String> misses = new HashSet<>();

//        log.info("---- loadWithCache START ----");
//        log.info("Keys requested: {}", keys);

        // Cache hits + misses
        keys.forEach(key -> {
            T value = cache.getIfPresent(key);

            if (value != null) {
//                log.info("[CACHE HIT] key={} value={}", key, value);
                cached.put(key, value);
            } else {
//                log.info("[CACHE MISS] key={}", key);
                misses.add(key);
            }
        });

//        log.info("Cache hits: {}", cached.keySet());
//        log.info("Cache misses: {}", misses);

        // Everything was cached
        if (misses.isEmpty()) {
//            log.info("All keys served from cache");
//            log.info("---- loadWithCache END ----");
            return Mono.just(cached);
        }

//        log.info("Fetching {} keys from DB...", misses.size());

        // Fetch missing keys from DB
        return dbLoader.apply(misses)
                .map(dbResults -> {

//                    log.info("DB returned: {}", dbResults);

                    dbResults.forEach((uuid, value) -> {
                        if (value != null) {
//                            log.info("[CACHE PUT] key={} value={}", uuid, value);
                            cache.put(uuid, value);
                        } else {
//                            log.info("[CACHE PUT SKIPPED] key={} value=null", uuid);
                        }
                    });

                    cached.putAll(dbResults);

//                    log.info("Merged result: {}", cached);
//                    log.info("---- loadWithCache END ----");

                    return cached;
                });

    }
}