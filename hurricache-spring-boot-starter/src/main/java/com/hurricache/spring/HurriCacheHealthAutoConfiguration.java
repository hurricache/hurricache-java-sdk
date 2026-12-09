package com.hurricache.spring;

import com.hurricache.client.intf.HurriCacheClientInterface;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * Actuator health endpoint for the HurriCache client. Active only when
 * spring-boot-actuator is on the classpath.
 */
@AutoConfiguration(after = HurriCacheAutoConfiguration.class)
@ConditionalOnClass(HealthIndicator.class)
public class HurriCacheHealthAutoConfiguration {

    @Bean
    @ConditionalOnBean(HurriCacheClientInterface.class)
    @ConditionalOnMissingBean
    public HurriCacheHealthIndicator hurriCacheHealthIndicator(HurriCacheClientInterface client) {
        return new HurriCacheHealthIndicator(client);
    }
}
