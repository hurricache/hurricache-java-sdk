package com.hurricache.spring;

import com.hurricache.client.FastCacheAsyncSmartClient;
import com.hurricache.client.intf.HurriCacheClientInterface;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;

/**
 * Reports cluster/smart readiness when running against a cluster; a standalone
 * client has no discovery phase and is reported UP once constructed.
 */
public class HurriCacheHealthIndicator implements HealthIndicator {

    private final HurriCacheClientInterface client;

    public HurriCacheHealthIndicator(HurriCacheClientInterface client) {
        this.client = client;
    }

    @Override
    public Health health() {
        if (client instanceof FastCacheAsyncSmartClient smart) {
            if (smart.getReadyFlag()) {
                return Health.up()
                        .withDetail("mode", "smart")
                        .withDetail("target", smart.getTarget())
                        .build();
            }
            return Health.down()
                    .withDetail("mode", "smart")
                    .withDetail("reason", "cluster topology not discovered yet")
                    .build();
        }
        return Health.up().withDetail("mode", "standalone").build();
    }
}
