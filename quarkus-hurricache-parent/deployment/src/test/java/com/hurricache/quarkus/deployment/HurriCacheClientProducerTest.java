package com.hurricache.quarkus.deployment;

import jakarta.inject.Inject;

import com.hurricache.client.FastCacheAsyncStandaloneClient;
import com.hurricache.client.intf.HurriCacheClientInterface;
import io.quarkus.test.QuarkusUnitTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class HurriCacheClientProducerTest {

    @RegisterExtension
    static final QuarkusUnitTest config = new QuarkusUnitTest()
            .overrideConfigKey("quarkus.hurricache.mode", "standalone")
            .overrideConfigKey("quarkus.hurricache.endpoint", "127.0.0.1:59999");

    @Inject
    HurriCacheClientInterface client;

    @Test
    void producesStandaloneClientInStandaloneMode() {
        assertNotNull(client);
        assertInstanceOf(FastCacheAsyncStandaloneClient.class, client);
    }
}
