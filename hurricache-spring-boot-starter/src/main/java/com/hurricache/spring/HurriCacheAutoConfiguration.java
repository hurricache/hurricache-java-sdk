package com.hurricache.spring;

import com.hurricache.client.FastCacheAsyncSmartClient;
import com.hurricache.client.FastCacheAsyncStandaloneClient;
import com.hurricache.client.TlsConfig;
import com.hurricache.client.intf.HurriCacheClientInterface;
import com.hurricache.spring.cache.HurriCacheCacheManager;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Auto-configuration for the HurriCache client (cluster-smart or standalone)
 * and the Spring Cache manager.
 */
@AutoConfiguration
@ConditionalOnClass(HurriCacheClientInterface.class)
@EnableConfigurationProperties(HurriCacheProperties.class)
public class HurriCacheAutoConfiguration {

    @Bean(destroyMethod = "shutdown")
    @ConditionalOnMissingBean
    public HurriCacheClientInterface hurriCacheClient(HurriCacheProperties properties) {
        TlsConfig tls = buildTls(properties.getTls());
        if (properties.getMode() == HurriCacheProperties.Mode.STANDALONE) {
            String[] hostPort = properties.getEndpoint().split(":");
            if (hostPort.length != 2) {
                throw new IllegalArgumentException(
                        "hurricache.endpoint must be host:port, got: " + properties.getEndpoint());
            }
            return new FastCacheAsyncStandaloneClient(
                    hostPort[0],
                    Integer.parseInt(hostPort[1]),
                    properties.getClientId(),
                    properties.getTimeout(),
                    tls);
        }
        return new FastCacheAsyncSmartClient(
                properties.getCoordinators(),
                properties.getClientId(),
                properties.getTimeout(),
                properties.getCompressionThreshold(),
                tls);
    }

    // TlsConfig сам валидирует пару cert/key и читаемость файлов
    private static TlsConfig buildTls(HurriCacheProperties.Tls tls) {
        if (tls == null || !tls.isEnabled()) {
            return null;
        }
        TlsConfig.Builder builder = TlsConfig.builder();
        if (tls.getCaFile() != null) {
            builder.caFile(tls.getCaFile());
        }
        if (tls.getCertFile() != null) {
            builder.certFile(tls.getCertFile());
        }
        if (tls.getKeyFile() != null) {
            builder.keyFile(tls.getKeyFile());
        }
        if (tls.getServerName() != null) {
            builder.serverName(tls.getServerName());
        }
        return builder.build();
    }

    @Bean
    @ConditionalOnMissingBean
    public HurriCacheCacheManager hurriCacheCacheManager(HurriCacheClientInterface client,
                                                         HurriCacheProperties properties) {
        return new HurriCacheCacheManager(client, properties.getCacheTtls(),
                                          properties.getDefaultTtl(), properties.getTimeout());
    }
}
