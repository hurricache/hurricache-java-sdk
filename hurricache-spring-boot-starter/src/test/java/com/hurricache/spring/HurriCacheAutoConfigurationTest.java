package com.hurricache.spring;

import com.hurricache.client.FastCacheAsyncSmartClient;
import com.hurricache.client.FastCacheAsyncStandaloneClient;
import com.hurricache.client.intf.HurriCacheClientInterface;
import com.hurricache.spring.cache.HurriCacheCacheManager;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class HurriCacheAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(HurriCacheAutoConfiguration.class));

    @Test
    void createsSmartClientByDefault() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(HurriCacheClientInterface.class);
            assertThat(context).hasSingleBean(HurriCacheCacheManager.class);
            assertThat(context.getBean(HurriCacheClientInterface.class))
                    .isInstanceOf(FastCacheAsyncSmartClient.class);
        });
    }

    @Test
    void createsStandaloneClientInStandaloneMode() {
        contextRunner
                .withPropertyValues(
                        "hurricache.mode=standalone",
                        "hurricache.endpoint=127.0.0.1:59999")
                .run(context -> {
                    assertThat(context).hasSingleBean(HurriCacheClientInterface.class);
                    assertThat(context.getBean(HurriCacheClientInterface.class))
                            .isInstanceOf(FastCacheAsyncStandaloneClient.class);
                });
    }

    @Test
    void rejectsMalformedStandaloneEndpoint() {
        contextRunner
                .withPropertyValues("hurricache.mode=standalone", "hurricache.endpoint=no-port")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void backsOffWhenUserProvidesOwnClient() {
        contextRunner
                .withBean(HurriCacheClientInterface.class,
                        () -> org.mockito.Mockito.mock(HurriCacheClientInterface.class))
                .run(context -> {
                    assertThat(context).hasSingleBean(HurriCacheClientInterface.class);
                    assertThat(context).doesNotHaveBean(FastCacheAsyncSmartClient.class);
                });
    }

    @Test
    void bindsCacheTtlProperties() {
        contextRunner
                .withPropertyValues(
                        "hurricache.cache-ttls.sessions=30s",
                        "hurricache.default-ttl=5m")
                .run(context -> {
                    HurriCacheProperties properties = context.getBean(HurriCacheProperties.class);
                    assertThat(properties.getCacheTtls()).containsKey("sessions");
                    assertThat(properties.getDefaultTtl()).hasMinutes(5);
                });
    }

    @Test
    void bindsTlsProperties() {
        var source = new org.springframework.boot.context.properties.source.MapConfigurationPropertySource(
                java.util.Map.of(
                        "hurricache.tls.enabled", "true",
                        "hurricache.tls.ca-file", "/tmp/ca.pem",
                        "hurricache.tls.server-name", "cache.internal"));
        HurriCacheProperties properties = new org.springframework.boot.context.properties.bind.Binder(source)
                .bind("hurricache", HurriCacheProperties.class)
                .get();
        HurriCacheProperties.Tls tls = properties.getTls();
        assertThat(tls.isEnabled()).isTrue();
        assertThat(tls.getCaFile()).isEqualTo("/tmp/ca.pem");
        assertThat(tls.getServerName()).isEqualTo("cache.internal");
    }

    @Test
    void failsFastWhenClientCertHasNoKey() {
        contextRunner
                .withPropertyValues(
                        "hurricache.mode=standalone",
                        "hurricache.endpoint=127.0.0.1:59999",
                        "hurricache.tls.enabled=true",
                        "hurricache.tls.cert-file=/tmp/client.pem")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .rootCause()
                            .isInstanceOf(IllegalArgumentException.class)
                            .hasMessageContaining("certFile and keyFile");
                });
    }
}
