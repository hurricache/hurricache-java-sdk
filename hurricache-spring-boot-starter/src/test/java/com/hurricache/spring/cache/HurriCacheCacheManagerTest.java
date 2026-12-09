package com.hurricache.spring.cache;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.hurricache.client.intf.HurriCacheClientInterface;
import com.hurricache.client.intf.Variant;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HurriCacheCacheManagerTest {

    private HurriCacheClientInterface client;
    private HurriCacheCacheManager manager;

    @BeforeEach
    void setUp() {
        client = Mockito.mock(HurriCacheClientInterface.class);
        manager = new HurriCacheCacheManager(client, Map.of("sessions", Duration.ofSeconds(30)),
                                             Duration.ZERO, Duration.ofSeconds(5));
    }

    @Test
    void createsNamedCachesLazily() {
        assertThat(manager.getCache("sessions")).isNotNull();
        assertThat(manager.getCache("sessions")).isSameAs(manager.getCache("sessions"));
        assertThat(manager.getCache("other")).isNotNull();
    }

    @Test
    void putCreatesAndGetReadsBack() {
        when(client.create(org.mockito.ArgumentMatchers.anyString(), any(), any(), any(), eq(0), any()))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(client.get(org.mockito.ArgumentMatchers.anyString())).thenReturn(
                CompletableFuture.completedFuture(Variant.ofBytes("v".getBytes())));

        manager.getCache("sessions").put("k1", "v");

        verify(client).create(eq("sessions:k1"), any(), any(), any(), eq(0), any());
        assertThat(manager.getCache("sessions").get("k1").get()).isEqualTo(Variant.ofBytes("v".getBytes()));
    }

    @Test
    void putOnExistingKeyFallsBackToReplace() {
        when(client.create(org.mockito.ArgumentMatchers.anyString(), any(), any(), any(), eq(0), any()))
                .thenReturn(CompletableFuture.failedFuture(
                        new StatusRuntimeException(Status.ALREADY_EXISTS)));
        when(client.replace(org.mockito.ArgumentMatchers.anyString(), any(), any(), any(), eq(0), any()))
                .thenReturn(CompletableFuture.completedFuture(null));

        manager.getCache("sessions").put("k1", "updated");

        verify(client).replace(eq("sessions:k1"), any(), any(), any(), eq(0), any());
    }

    @Test
    void getOnMissingKeyReturnsNull() {
        when(client.get(org.mockito.ArgumentMatchers.anyString())).thenReturn(CompletableFuture.failedFuture(
                new StatusRuntimeException(Status.NOT_FOUND)));

        assertThat(manager.getCache("sessions").get("absent")).isNull();
    }

    @Test
    void evictRemovesKey() {
        when(client.remove(org.mockito.ArgumentMatchers.anyString())).thenReturn(CompletableFuture.completedFuture(true));

        manager.getCache("sessions").evict("k1");

        verify(client).remove(eq("sessions:k1"));
    }
}
