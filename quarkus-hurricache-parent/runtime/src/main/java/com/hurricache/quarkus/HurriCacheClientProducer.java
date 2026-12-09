package com.hurricache.quarkus;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import com.hurricache.client.FastCacheAsyncSmartClient;
import com.hurricache.client.FastCacheAsyncStandaloneClient;
import com.hurricache.client.TlsConfig;
import com.hurricache.client.intf.HurriCacheClientInterface;

/**
 * Produces the HurriCache client from {@code quarkus.hurricache.*} configuration.
 */
@ApplicationScoped
public class HurriCacheClientProducer {

    @Produces
    @Singleton
    public HurriCacheClientInterface client(HurriCacheConfig config) {
        TlsConfig tls = buildTls(config.tls());
        if (config.mode() == HurriCacheConfig.Mode.STANDALONE) {
            String[] hostPort = config.endpoint().split(":");
            if (hostPort.length != 2) {
                throw new IllegalArgumentException(
                        "quarkus.hurricache.endpoint must be host:port, got: " + config.endpoint());
            }
            return new FastCacheAsyncStandaloneClient(
                    hostPort[0],
                    Integer.parseInt(hostPort[1]),
                    config.clientId(),
                    config.timeout(),
                    tls);
        }
        return new FastCacheAsyncSmartClient(
                config.coordinators(),
                config.clientId(),
                config.timeout(),
                config.compressionThreshold(),
                tls);
    }

    // TlsConfig сам валидирует пару cert/key и читаемость файлов
    private static TlsConfig buildTls(HurriCacheConfig.Tls tls) {
        if (tls == null || !tls.enabled()) {
            return null;
        }
        TlsConfig.Builder builder = TlsConfig.builder();
        tls.caFile().ifPresent(builder::caFile);
        tls.certFile().ifPresent(builder::certFile);
        tls.keyFile().ifPresent(builder::keyFile);
        tls.serverName().ifPresent(builder::serverName);
        return builder.build();
    }

    void dispose(@Disposes HurriCacheClientInterface client) {
        if (client instanceof FastCacheAsyncSmartClient smart) {
            smart.shutdown();
        } else if (client instanceof FastCacheAsyncStandaloneClient standalone) {
            standalone.shutdown();
        }
    }
}
