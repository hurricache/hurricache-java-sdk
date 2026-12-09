package com.hurricache.quarkus.deployment;

import java.util.Map;
import java.util.Optional;

import org.eclipse.microprofile.config.ConfigProvider;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

import io.quarkus.deployment.IsNormal;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.DevServicesResultBuildItem;
import io.quarkus.deployment.dev.devservices.DevServicesConfig;

/**
 * Dev Services: starts a standalone HurriCache container when no endpoint or
 * smart mode is explicitly configured, and wires quarkus.hurricache.endpoint
 * to it. Disable with quarkus.devservices.enabled=false.
 */
@io.quarkus.deployment.annotations.BuildSteps(onlyIf = { DevServicesConfig.Enabled.class, IsNormal.class })
public class HurriCacheDevServiceProcessor {

    private static final String IMAGE = "alexaborisov/fastcache-standalone-noavx512:latest";
    private static final int PORT = 50000;

    @BuildStep
    public DevServicesResultBuildItem devService() {
        // Пользовательская конфигурация побеждает dev service
        var config = ConfigProvider.getConfig();
        Optional<String> explicitMode = config.getOptionalValue("quarkus.hurricache.mode", String.class);
        Optional<String> explicitEndpoint = config.getOptionalValue("quarkus.hurricache.endpoint", String.class);
        if (explicitMode.isPresent() || explicitEndpoint.isPresent()) {
            return null;
        }

        GenericContainer<?> container = new GenericContainer<>(DockerImageName.parse(IMAGE))
                .withExposedPorts(PORT);
        container.start();
        String endpoint = container.getHost() + ":" + container.getMappedPort(PORT);

        return DevServicesResultBuildItem.owned()
                .name(HurriCacheProcessor.FEATURE)
                .serviceName("hurricache")
                .config(Map.of(
                        "quarkus.hurricache.mode", "standalone",
                        "quarkus.hurricache.endpoint", endpoint))
                .build();
    }
}
