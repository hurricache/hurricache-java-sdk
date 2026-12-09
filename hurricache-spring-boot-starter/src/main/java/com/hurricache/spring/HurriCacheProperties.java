package com.hurricache.spring;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for the HurriCache Spring Boot starter.
 */
@ConfigurationProperties(prefix = "hurricache")
public class HurriCacheProperties {

    public enum Mode {
        /** Smart client with coordinator-driven routing across the cluster. */
        SMART,
        /** Direct connection to a single standalone server. */
        STANDALONE,
    }

    /**
     * Client mode: SMART (cluster via coordinators) or STANDALONE (single node).
     */
    private Mode mode = Mode.SMART;

    /**
     * Coordinator endpoints (host:port) used by the smart client.
     */
    private List<String> coordinators = List.of("localhost:50051");

    /**
     * Standalone server endpoint (host:port) used when mode=standalone.
     */
    private String endpoint = "localhost:50000";

    /**
     * Default client id stamped on write operations (locks and per-client metrics).
     */
    private int clientId = 0;

    /**
     * Default per-call timeout.
     */
    private Duration timeout = Duration.ofSeconds(1);

    /**
     * Payload compression threshold in bytes.
     */
    private int compressionThreshold = 1024;

    /**
     * Default TTL applied to cache entries written through the cache manager
     * when no per-cache TTL is configured. Zero means no expiration.
     */
    private Duration defaultTtl = Duration.ZERO;

    /**
     * Per-cache TTL overrides keyed by cache name.
     */
    private Map<String, Duration> cacheTtls = new LinkedHashMap<>();

    /**
     * TLS settings for the gRPC channels.
     */
    private final Tls tls = new Tls();

    public static class Tls {
        /** Enables TLS for all HurriCache channels. */
        private boolean enabled = false;

        /** Root CA PEM used to verify the server. Omit for encryption-only mode. */
        private String caFile;

        /** Client certificate PEM (mTLS). Must be set together with keyFile. */
        private String certFile;

        /** Client private key PEM (mTLS). Must be set together with certFile. */
        private String keyFile;

        /** Overrides the server name used during the TLS handshake (SNI/authority). */
        private String serverName;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getCaFile() {
            return caFile;
        }

        public void setCaFile(String caFile) {
            this.caFile = caFile;
        }

        public String getCertFile() {
            return certFile;
        }

        public void setCertFile(String certFile) {
            this.certFile = certFile;
        }

        public String getKeyFile() {
            return keyFile;
        }

        public void setKeyFile(String keyFile) {
            this.keyFile = keyFile;
        }

        public String getServerName() {
            return serverName;
        }

        public void setServerName(String serverName) {
            this.serverName = serverName;
        }
    }

    public List<String> getCoordinators() {
        return coordinators;
    }

    public void setCoordinators(List<String> coordinators) {
        this.coordinators = coordinators;
    }

    public Mode getMode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public int getClientId() {
        return clientId;
    }

    public void setClientId(int clientId) {
        this.clientId = clientId;
    }

    public Duration getTimeout() {
        return timeout;
    }

    public void setTimeout(Duration timeout) {
        this.timeout = timeout;
    }

    public int getCompressionThreshold() {
        return compressionThreshold;
    }

    public void setCompressionThreshold(int compressionThreshold) {
        this.compressionThreshold = compressionThreshold;
    }

    public Duration getDefaultTtl() {
        return defaultTtl;
    }

    public void setDefaultTtl(Duration defaultTtl) {
        this.defaultTtl = defaultTtl;
    }

    public Map<String, Duration> getCacheTtls() {
        return cacheTtls;
    }

    public void setCacheTtls(Map<String, Duration> cacheTtls) {
        this.cacheTtls = cacheTtls;
    }

    public Tls getTls() {
        return tls;
    }
}
