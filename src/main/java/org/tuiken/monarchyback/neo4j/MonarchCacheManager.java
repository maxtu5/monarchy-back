package org.tuiken.monarchyback.neo4j;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Service;
import org.tuiken.monarchyback.model.nodes.MonarchNode;
import org.tuiken.monarchyback.model.nodes.ReignNode;
import org.tuiken.monarchyback.model.nodes.ThroneNode;

import java.time.Duration;
import java.util.List;

@Service
public class MonarchCacheManager {

    public final Cache<String, MonarchNode> fatherCache;
    public final Cache<String, MonarchNode> motherCache;
    public final Cache<String, List<MonarchNode>> childrenCache;
    public final Cache<String, List<ReignNode>> reignsCache;
    public final Cache<String, ReignNode> predecessorCache;
    public final Cache<String, ReignNode> successorCache;
    public final Cache<String, MonarchNode> monarchCache;
    public final Cache<String, MonarchNode> monarchInReignCache;
    public final Cache<String, ThroneNode> throneCache;
    public final Cache<String, ReignNode> latestReignCache;
    public final Cache<String, List<ReignNode>> throneReignsCache;

    public MonarchCacheManager() {
        fatherCache = buildMonarchCache();
        motherCache = buildMonarchCache();
        childrenCache = buildListCache();
        reignsCache = buildReignListCache();
        predecessorCache = buildReignCache();
        successorCache = buildReignCache();
        monarchCache = buildMonarchCache();
        monarchInReignCache = buildMonarchInReignCache();
        throneCache = buildThroneCache();
        latestReignCache = buildReignCache();
        throneReignsCache = buildReignListCache();
    }

    private <T> Cache<String, T> buildReignListCache() {
        return Caffeine.newBuilder()
                .recordStats()
                .maximumSize(50_000)
                .expireAfterWrite(Duration.ofHours(1))
                .build();
    }

    private <T> Cache<String, T> buildMonarchCache() {
        return Caffeine.newBuilder()
                .recordStats()
                .maximumSize(50_000)
                .expireAfterWrite(Duration.ofHours(1))
                .build();
    }

    private <T> Cache<String, T> buildMonarchInReignCache() {
        return Caffeine.newBuilder()
                .recordStats()
                .maximumSize(50_000)
                .expireAfterWrite(Duration.ofHours(1))
                .build();
    }

    private <T> Cache<String, List<T>> buildListCache() {
        return Caffeine.newBuilder()
                .recordStats()
                .maximumSize(50_000)
                .expireAfterWrite(Duration.ofHours(1))
                .build();
    }

    private Cache<String, ReignNode> buildReignCache() {
        return Caffeine.newBuilder()
                .recordStats()
                .maximumSize(50_000)
                .expireAfterWrite(Duration.ofHours(1))
                .build();
    }

    private <T> Cache<String, T> buildThroneCache() {
        return Caffeine.newBuilder()
                .recordStats()
                .maximumSize(50_000)
                .expireAfterWrite(Duration.ofHours(1))
                .build();
    }
}
