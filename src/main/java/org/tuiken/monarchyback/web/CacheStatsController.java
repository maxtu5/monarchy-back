package org.tuiken.monarchyback.web;

import com.github.benmanes.caffeine.cache.Cache;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.tuiken.monarchyback.neo4j.MonarchCacheManager;

import java.util.Map;

@RestController
@RequestMapping("/cache")
@RequiredArgsConstructor
public class CacheStatsController {

    private final MonarchCacheManager cacheManager;

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return Map.of(
                "fatherCache", stats(cacheManager.fatherCache),
                "motherCache", stats(cacheManager.motherCache),
                "childrenCache", stats(cacheManager.childrenCache),
                "reignsCache", stats(cacheManager.reignsCache),
                "predecessorCache", stats(cacheManager.predecessorCache),
                "successorCache", stats(cacheManager.successorCache),
                "monarchCache", stats(cacheManager.monarchCache)
        );
    }

    private Map<String, Object> stats(Cache<?, ?> cache) {
        var s = cache.stats();
        return Map.of(
                "hitCount", s.hitCount(),
                "missCount", s.missCount(),
                "loadSuccessCount", s.loadSuccessCount(),
                "loadFailureCount", s.loadFailureCount(),
                "evictionCount", s.evictionCount(),
                "hitRate", s.hitRate(),
                "missRate", s.missRate()
        );
    }
}
