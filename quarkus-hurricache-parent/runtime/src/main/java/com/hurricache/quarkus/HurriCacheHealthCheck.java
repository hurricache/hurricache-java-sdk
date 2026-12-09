package com.hurricache.quarkus;

import com.hurricache.client.FastCacheAsyncSmartClient;
import com.hurricache.client.intf.HurriCacheClientInterface;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.HealthCheckResponseBuilder;
import org.eclipse.microprofile.health.Readiness;

/**
 * Readiness: smart mode waits for cluster topology discovery; standalone is ready
 * once constructed (no discovery phase).
 */
@Readiness
@ApplicationScoped
public class HurriCacheHealthCheck implements HealthCheck {

    @Inject
    HurriCacheClientInterface client;

    @Override
    public HealthCheckResponse call() {
        if (client instanceof FastCacheAsyncSmartClient smart) {
            boolean ready = smart.getReadyFlag();
            HealthCheckResponseBuilder builder = HealthCheckResponse
                    .named("HurriCache connection")
                    .withData("mode", "smart")
                    .withData("target", smart.getTarget());
            if (ready) {
                return builder.up().build();
            }
            return builder.down().withData("reason", "cluster topology not discovered yet").build();
        }
        return HealthCheckResponse.up("HurriCache connection (standalone)");
    }
}
