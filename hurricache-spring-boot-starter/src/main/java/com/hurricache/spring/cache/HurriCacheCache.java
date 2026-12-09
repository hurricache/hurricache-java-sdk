package com.hurricache.spring.cache;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.hurricache.client.intf.HurriCacheClientInterface;
import com.hurricache.client.intf.Variant;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.springframework.cache.Cache;
import org.springframework.cache.support.SimpleValueWrapper;

/**
 * Spring {@link Cache} backed by a HurriCache scalar key.
 * <p>
 * Keys are namespaced as {@code <cacheName>:<key>}. HurriCache separates create
 * and replace; {@link #put(Object, Object)} maps Spring's upsert to
 * create-then-replace-on-ALREADY_EXISTS (idempotent).
 * <p>
 * Values are stored as byte payloads: {@link Variant}, {@code byte[]} and
 * {@code String} (UTF-8) are supported.
 */
public class HurriCacheCache implements Cache {

    private final String name;
    private final HurriCacheClientInterface client;
    private final Duration ttl;
    private final Duration timeout;

    public HurriCacheCache(String name, HurriCacheClientInterface client, Duration ttl, Duration timeout) {
        this.name = name;
        this.client = client;
        this.ttl = ttl;
        this.timeout = timeout;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public HurriCacheClientInterface getNativeCache() {
        return client;
    }

    private String cacheKey(Object key) {
        return name + ":" + String.valueOf(key);
    }

    private <T> T await(CompletableFuture<T> future) {
        try {
            return future.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            throw new IllegalStateException("HurriCache call timed out after " + timeout, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while calling HurriCache", e);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException("HurriCache call failed", e.getCause());
        }
    }

    private static boolean isAlreadyExists(ExecutionException e) {
        return e.getCause() instanceof StatusRuntimeException sre
                && sre.getStatus().getCode() == Status.Code.ALREADY_EXISTS;
    }

    private Variant toVariant(Object value) {
        if (value instanceof Variant variant) {
            return variant;
        }
        if (value instanceof byte[] bytes) {
            return Variant.ofBytes(bytes);
        }
        if (value instanceof String string) {
            return Variant.ofBytes(string.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        throw new IllegalArgumentException(
                "Unsupported cache value type " + value.getClass().getName()
                        + "; use Variant, byte[] or String");
    }

    @Override
    public ValueWrapper get(Object key) {
        Variant value = getVariant(key);
        return value == null ? null : new SimpleValueWrapper(value);
    }

    // NOT_FOUND (нет ключа) = cache miss, а не ошибка
    private Variant getVariant(Object key) {
        try {
            Variant value = await(client.get(cacheKey(key)));
            return value == null || value.isNone() ? null : value;
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) {
                return null;
            }
            throw e;
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(Object key, Class<T> type) {
        Variant value = getVariant(key);
        if (value == null) {
            return null;
        }
        if (type.isInstance(value)) {
            return (T) value;
        }
        if (type == byte[].class) {
            return (T) value.bytesValue();
        }
        if (type == String.class) {
            return (T) new String(value.bytesValue(), java.nio.charset.StandardCharsets.UTF_8);
        }
        throw new IllegalArgumentException("Cannot read HurriCache entry as " + type.getName());
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(Object key, java.util.concurrent.Callable<T> valueLoader) {
        ValueWrapper wrapper = get(key);
        if (wrapper != null) {
            return (T) wrapper.get();
        }
        T value;
        try {
            value = valueLoader.call();
        } catch (Exception e) {
            throw new IllegalStateException("Cache value loader failed for key " + key, e);
        }
        put(key, value);
        return value;
    }

    @Override
    public void put(Object key, Object value) {
        if (value == null) {
            return;
        }
        String cacheKey = cacheKey(key);
        Variant variant = toVariant(value);
        Duration entryTtl = ttl.isZero() ? null : ttl;
        try {
            await(client.create(cacheKey, null, variant, entryTtl, 0, timeout));
        } catch (RuntimeException e) {
            // Spring Cache put() — upsert: существующий ключ обновляем
            if (!(e instanceof StatusRuntimeException sre
                    && sre.getStatus().getCode() == Status.Code.ALREADY_EXISTS)) {
                throw e;
            }
            await(client.replace(cacheKey, null, variant, entryTtl, 0, timeout));
        }
    }

    @Override
    public ValueWrapper putIfAbsent(Object key, Object value) {
        if (value == null) {
            return get(key);
        }
        String cacheKey = cacheKey(key);
        Variant variant = toVariant(value);
        try {
            await(client.create(cacheKey, null, variant, ttl.isZero() ? null : ttl, 0, timeout));
            return null;
        } catch (RuntimeException e) {
            if (!(e instanceof StatusRuntimeException sre
                    && sre.getStatus().getCode() == Status.Code.ALREADY_EXISTS)) {
                throw e;
            }
            return get(key);
        }
    }

    @Override
    public void evict(Object key) {
        await(client.remove(cacheKey(key)));
    }

    @Override
    public boolean evictIfPresent(Object key) {
        return await(client.remove(cacheKey(key)));
    }

    @Override
    public void clear() {
        throw new UnsupportedOperationException(
                "HurriCache has no namespace flush; clear() is not supported");
    }

    @Override
    public boolean invalidate() {
        return false;
    }
}
