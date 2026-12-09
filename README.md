# HurriCache Java SDK

Spring integration and higher-level modules on top of the [HurriCache Java client](https://github.com/hurricache/hurricache-java-client).

## hurricache-spring-boot-starter

Auto-configuration for the HurriCache client plus Spring Cache support.

```xml
<dependency>
    <groupId>com.hurricache</groupId>
    <artifactId>hurricache-spring-boot-starter</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

### Configuration

```yaml
hurricache:
  # smart (cluster, default) or standalone (single node)
  mode: smart
  coordinators:                # smart mode
    - "10.0.0.11:50051"
    - "10.0.0.12:50051"
  endpoint: "127.0.0.1:50000"  # standalone mode
  client-id: 0
  timeout: 1s
  default-ttl: 0s              # 0 = no expiration
  cache-ttls:                  # per-cache overrides
    sessions: 30m
  tls:                         # optional, applies to all HurriCache channels
    enabled: true
    ca-file: /path/to/ca.pem        # omit for encryption-only (no server verification)
    cert-file: /path/to/client.pem  # mTLS: must be set together with key-file
    key-file: /path/to/client.key
    server-name: cache.internal     # optional SNI/authority override
```

### Beans

- `HurriCacheClientInterface hurriCacheClient` — `FastCacheAsyncSmartClient` in smart mode, `FastCacheAsyncStandaloneClient` in standalone mode. Backed off when the application defines its own client bean.
- `HurriCacheCacheManager` — Spring Cache support (`@Cacheable`, `@CacheEvict`, …). Keys are namespaced as `<cacheName>:<key>`; values are `Variant`, `byte[]` or `String`.
- `HurriCacheHealthIndicator` — actuator health (smart mode reports topology discovery; standalone reports UP once constructed). Active only when actuator is on the classpath.

### Cache semantics

HurriCache separates create and replace. `Cache.put` maps to create with a fallback to replace on `ALREADY_EXISTS`. `Cache.get` maps `NOT_FOUND` to a cache miss. `clear()` is unsupported (no namespace flush in HurriCache).

### Build

```bash
JAVA_HOME=<jdk-24> mvn install
```

Requires the HurriCache Java client (`com.hurricache:hurricache-client:1.0-SNAPSHOT`) in the local Maven repository or an accessible artifact repository.
