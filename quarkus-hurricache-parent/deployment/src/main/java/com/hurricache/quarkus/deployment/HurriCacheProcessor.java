package com.hurricache.quarkus.deployment;

import com.hurricache.quarkus.HurriCacheClientProducer;
import com.hurricache.quarkus.HurriCacheConfig;
import com.hurricache.quarkus.HurriCacheHealthCheck;
import io.quarkus.arc.deployment.AdditionalBeanBuildItem;
import io.quarkus.deployment.Capabilities;
import io.quarkus.deployment.Capability;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.FeatureBuildItem;
import io.quarkus.smallrye.health.deployment.spi.HealthBuildItem;

/**
 * Feature registration and health wiring for the HurriCache extension.
 */
public class HurriCacheProcessor {

    public static final String FEATURE = "hurricache";

    @BuildStep
    FeatureBuildItem feature() {
        return new FeatureBuildItem(FEATURE);
    }

    @BuildStep
    void beans(BuildProducer<AdditionalBeanBuildItem> beans) {
        beans.produce(AdditionalBeanBuildItem.unremovableOf(HurriCacheClientProducer.class));
        beans.produce(AdditionalBeanBuildItem.unremovableOf(HurriCacheConfig.class));
    }

    @BuildStep
    void health(Capabilities capabilities, BuildProducer<HealthBuildItem> health) {
        if (capabilities.isPresent(Capability.SMALLRYE_HEALTH)) {
            health.produce(new HealthBuildItem(HurriCacheHealthCheck.class.getName(), true));
        }
    }
}
