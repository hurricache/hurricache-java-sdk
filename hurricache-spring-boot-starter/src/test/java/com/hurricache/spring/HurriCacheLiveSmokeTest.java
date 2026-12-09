package com.hurricache.spring;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Duration;

import com.hurricache.client.FastCacheAsyncSmartClient;
import com.hurricache.client.intf.HurriCacheClientInterface;
import com.hurricache.client.intf.Variant;
import com.hurricache.spring.cache.HurriCacheCacheManager;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.actuate.health.Status;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.cache.Cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Live smoke test against running HurriCache servers.
 * Skipped when the endpoints are not reachable (CI without infrastructure).
 */
class HurriCacheLiveSmokeTest {

    private static final String STANDALONE = "127.0.0.1:40000";
    private static final String COORDINATOR = "192.168.0.123:51000";

    private static boolean reachable(String hostPort) {
        String[] hostAndPort = hostPort.split(":");
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(hostAndPort[0], Integer.parseInt(hostAndPort[1])), 500);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static void cacheRoundtrip(ApplicationContextRunner runner) {
        runner.run(context -> {
            HurriCacheCacheManager cacheManager = context.getBean(HurriCacheCacheManager.class);
            Cache cache = cacheManager.getCache("live-smoke");
            String key = "smoke-" + System.nanoTime();

            cache.put(key, "value1");
            assertThat(cache.get(key)).isNotNull();
            assertThat(((Variant) cache.get(key).get()).bytesValue()).isEqualTo("value1".getBytes());

            // upsert: create -> ALREADY_EXISTS -> replace
            cache.put(key, "value2");
            assertThat(((Variant) cache.get(key).get()).bytesValue()).isEqualTo("value2".getBytes());

            cache.evict(key);
            assertThat(cache.get(key)).isNull();

            HealthIndicator health = context.getBean(HurriCacheHealthIndicator.class);
            assertThat(health.health().getStatus()).isEqualTo(Status.UP);
        });
    }

    @Test
    void standaloneModeAgainstStandaloneServer() {
        assumeTrue(reachable(STANDALONE), "standalone server is not reachable");
        cacheRoundtrip(new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        HurriCacheAutoConfiguration.class, HurriCacheHealthAutoConfiguration.class))
                .withPropertyValues(
                        "hurricache.mode=standalone",
                        "hurricache.endpoint=" + STANDALONE,
                        "hurricache.timeout=5s"));
    }

    @Test
    void smartModeAgainstCluster() {
        assumeTrue(reachable(COORDINATOR), "coordinator is not reachable");
        cacheRoundtrip(new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        HurriCacheAutoConfiguration.class, HurriCacheHealthAutoConfiguration.class))
                .withPropertyValues(
                        "hurricache.mode=smart",
                        "hurricache.coordinators=" + COORDINATOR,
                        "hurricache.timeout=5s"));
    }

    @Test
    void smartClientDiscoversTopology() {
        assumeTrue(reachable(COORDINATOR), "coordinator is not reachable");
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(HurriCacheAutoConfiguration.class))
                .withPropertyValues(
                        "hurricache.mode=smart",
                        "hurricache.coordinators=" + COORDINATOR,
                        "hurricache.timeout=5s")
                .run(context -> {
                    var client = (FastCacheAsyncSmartClient) context.getBean(HurriCacheClientInterface.class);
                    long deadline = System.currentTimeMillis() + Duration.ofSeconds(10).toMillis();
                    while (!client.getReadyFlag() && System.currentTimeMillis() < deadline) {
                        Thread.sleep(100);
                    }
                    assertThat(client.getReadyFlag()).isTrue();
                });
    }
}
