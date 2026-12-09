package com.hurricache.spring.cache;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.hurricache.client.intf.HurriCacheClientInterface;
import org.springframework.cache.Cache;
import org.springframework.cache.support.AbstractCacheManager;

/**
 * Lazily creates HurriCache-backed caches. Per-cache TTL comes from
 * {@code hurricache.cache-ttls}, falling back to {@code hurricache.default-ttl}.
 */
public class HurriCacheCacheManager extends AbstractCacheManager {

    private final HurriCacheClientInterface client;
    private final Map<String, Duration> ttls;
    private final Duration defaultTtl;
    private final Duration timeout;
    private final Map<String, HurriCacheCache> caches = new ConcurrentHashMap<>();

    public HurriCacheCacheManager(HurriCacheClientInterface client,
                                  Map<String, Duration> ttls,
                                  Duration defaultTtl,
                                  Duration timeout) {
        this.client = client;
        this.ttls = Map.copyOf(ttls);
        this.defaultTtl = defaultTtl;
        this.timeout = timeout;
    }

    @Override
    protected Collection<? extends Cache> loadCaches() {
        return List.of();
    }

    @Override
    protected Cache getMissingCache(String name) {
        return caches.computeIfAbsent(name, cacheName -> new HurriCacheCache(
                cacheName, client, ttls.getOrDefault(cacheName, defaultTtl), timeout));
    }
}
