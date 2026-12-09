package com.hurricache.quarkus;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

/**
 * Quarkus configuration for the HurriCache client (prefix {@code quarkus.hurricache}).
 */
@ConfigMapping(prefix = "quarkus.hurricache")
public interface HurriCacheConfig {

    enum Mode {
        /** Smart client with coordinator-driven routing across the cluster. */
        SMART,
        /** Direct connection to a single standalone server. */
        STANDALONE
    }

    /** Client mode: smart (cluster via coordinators) or standalone (single node). */
    @WithDefault("smart")
    Mode mode();

    /** Coordinator endpoints (host:port) used in smart mode. */
    @WithDefault("localhost:50051")
    List<String> coordinators();

    /** Standalone server endpoint (host:port) used in standalone mode. */
    @WithDefault("localhost:50000")
    String endpoint();

    /** Default client id stamped on write operations. */
    @WithDefault("0")
    int clientId();

    /** Default per-call timeout. */
    @WithDefault("1s")
    Duration timeout();

    /** Payload compression threshold in bytes. */
    @WithDefault("1024")
    int compressionThreshold();

    /** TLS settings for the gRPC channels. */
    Tls tls();

    interface Tls {
        /** Enables TLS for all HurriCache channels. */
        @WithDefault("false")
        boolean enabled();

        /** Root CA PEM used to verify the server. Omit for encryption-only mode. */
        Optional<String> caFile();

        /** Client certificate PEM (mTLS). Must be set together with keyFile. */
        Optional<String> certFile();

        /** Client private key PEM (mTLS). Must be set together with certFile. */
        Optional<String> keyFile();

        /** Overrides the server name used during the TLS handshake (SNI/authority). */
        Optional<String> serverName();
    }
}
