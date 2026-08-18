package org.tuiken.monarchyback.neo4j;

import lombok.RequiredArgsConstructor;
import org.dataloader.DataLoader;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;
import org.tuiken.monarchyback.dal.MonarchNodeRepository;
import org.tuiken.monarchyback.dal.ThroneNodeRepository;
import org.tuiken.monarchyback.model.nodes.MonarchNode;
import org.tuiken.monarchyback.model.input.MonarchFilterOrder.*;
import org.tuiken.monarchyback.model.nodes.ReignNode;
import org.tuiken.monarchyback.model.nodes.ThroneNode;
import org.tuiken.monarchyback.services.MonarchService;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.springframework.beans.BeanUtils.copyProperties;

@Controller
@RequiredArgsConstructor
public class MonarchFilterOrderPaginationResolver {

    private final MonarchService monarchService;
    private final MonarchCacheManager cacheManager;
    private final MonarchNodeRepository monarchRepository;
    private final ThroneNodeRepository throneNodeRepository;

    @QueryMapping
    public Mono<ThroneNode> throne(@Argument String country) {
        ThroneNode cached = cacheManager.throneCache.getIfPresent(country);
        if (cached != null) {
            return Mono.just(cached);
        }
        return Mono.fromCallable(() -> throneNodeRepository.findByCountry(country).orElse(null))
                .subscribeOn(Schedulers.boundedElastic())
                .mapNotNull(projection -> {
                    ThroneNode node = new ThroneNode();
                    copyProperties(projection, node);
                    return node;
                })
                .timeout(Duration.ofSeconds(5))
                .doOnNext(throne -> cacheManager.throneCache.put(country, throne));
    }

    @SchemaMapping(typeName = "ThroneNode", field = "latestReign")
    public Mono<ReignNode> latestReign(ThroneNode throne, DataLoader<String, ReignNode> latestReignLoader) {
        return Mono.fromFuture(latestReignLoader.load(throne.getUuid()));
    }

    @SchemaMapping(typeName = "ThroneNode", field = "reigns")
    public Mono<List<ReignNode>> reigns(ThroneNode throne, DataLoader<String, List<ReignNode>> throneReignsLoader) {
        return Mono.fromFuture(throneReignsLoader.load(throne.getUuid()));
    }

    @QueryMapping
    public List<MonarchNode> monarchs(
            @Argument MonarchFilter filter,
            @Argument MonarchOrder order,
            @Argument int skip,
            @Argument int limit) {

        return monarchService.queryMonarchs(filter, order, skip, limit);
    }

    @QueryMapping
    public Mono<MonarchNode> monarch(@Argument String uuid) {
        MonarchNode cached = cacheManager.monarchCache.getIfPresent(uuid);
        if (cached != null) {
            return Mono.just(cached);
        }

        return Mono.fromCallable(() -> monarchRepository.findProjectedByUuid(uuid).orElse(null))
                .subscribeOn(Schedulers.boundedElastic())
                .mapNotNull(projection -> {
                    MonarchNode node = new MonarchNode();
                    copyProperties(projection, node);
                    return node;
                })
                .timeout(Duration.ofSeconds(5))
                .doOnNext(monarch -> cacheManager.monarchCache.put(uuid, monarch));
    }

    @SchemaMapping(typeName = "MonarchNode", field = "father")
    public CompletableFuture<MonarchNode> father(
            MonarchNode m,
            DataLoader<String, MonarchNode> fatherLoader
    ) {
        return fatherLoader.load(m.getUuid());
    }

    @SchemaMapping(typeName = "MonarchNode", field = "mother")
    public CompletableFuture<MonarchNode> mother(
            MonarchNode m,
            DataLoader<String, MonarchNode> motherLoader
    ) {
        return motherLoader.load(m.getUuid());
    }

    @SchemaMapping(typeName = "MonarchNode", field = "paternalChildren")
    public CompletableFuture<List<MonarchNode>> paternalChildren(
            MonarchNode m,
            DataLoader<String, List<MonarchNode>> childrenLoader
    ) {
        return childrenLoader.load(m.getUuid());
    }

    @SchemaMapping(typeName = "MonarchNode", field = "maternalChildren")
    public CompletableFuture<List<MonarchNode>> maternalChildren(
            MonarchNode m,
            DataLoader<String, List<MonarchNode>> childrenLoader
    ) {
        return childrenLoader.load(m.getUuid());
    }

    @SchemaMapping(typeName = "MonarchNode", field = "reigns")
    public CompletableFuture<List<ReignNode>> reigns(
            MonarchNode m,
            DataLoader<String, List<ReignNode>> reignsLoader
    ) {
        return reignsLoader.load(m.getUuid());
    }

    @SchemaMapping(typeName = "ReignNode", field = "predecessor")
    public CompletableFuture<ReignNode> predecessor(
            ReignNode r,
            DataLoader<String, ReignNode> predecessorLoader
    ) {
        return predecessorLoader.load(r.getUuid());
    }

    @SchemaMapping(typeName = "ReignNode", field = "successor")
    public CompletableFuture<ReignNode> successor(
            ReignNode r,
            DataLoader<String, ReignNode> successorLoader
    ) {
        return successorLoader.load(r.getUuid());
    }

    @SchemaMapping(typeName = "ReignNode", field = "monarch")
    public CompletableFuture<MonarchNode> monarch(
            ReignNode r,
            DataLoader<String, MonarchNode> monarchLoader
    ) {
        return monarchLoader.load(r.getUuid());
    }
}
