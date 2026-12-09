# HurriCache Java SDK

[![](https://jitpack.io/v/hurricache/hurricache-java-sdk.svg)](https://jitpack.io/#hurricache/hurricache-java-sdk)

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

## JitPack

Both the client and this SDK are available via [JitPack](https://jitpack.io). Add the repository:

```xml
<repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
</repository>
```

Client (single-module repo — artifact id is the repo name on JitPack):

```xml
<dependency>
    <groupId>com.github.hurricache</groupId>
    <artifactId>hurricache-java-client</artifactId>
    <version>hurricache-java-client-26.48</version> <!-- or main-SNAPSHOT for the main branch head -->
</dependency>
```

SDK modules (multi-module repo — module artifact ids are preserved):

```xml
<dependency>
    <groupId>com.github.hurricache.hurricache-java-sdk</groupId>
    <artifactId>hurricache-spring-boot-starter</artifactId>
    <version>hurricache-sdk-26.48</version>
</dependency>
<dependency>
    <groupId>com.github.hurricache.hurricache-java-sdk</groupId>
    <artifactId>quarkus-hurricache</artifactId>
    <version>hurricache-sdk-26.48</version>
</dependency>
```

The SDK jitpack build compiles the client from `hurricache-java-client` main and rewrites the dependency to JitPack coordinates, so consumers only need the JitPack repository.

## quarkus-hurricache

Quarkus extension (JVM mode) — same client modes as the Spring starter, plus Dev Services.

```xml
<dependency>
    <groupId>com.hurricache</groupId>
    <artifactId>quarkus-hurricache</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

### Configuration

```properties
# smart (cluster, default) or standalone
quarkus.hurricache.mode=smart
quarkus.hurricache.coordinators=10.0.0.11:50051,10.0.0.12:50051
quarkus.hurricache.endpoint=127.0.0.1:50000   # standalone mode
quarkus.hurricache.client-id=0
quarkus.hurricache.timeout=1s
quarkus.hurricache.compression-threshold=1024

# optional TLS
quarkus.hurricache.tls.enabled=true
quarkus.hurricache.tls.ca-file=/path/to/ca.pem
quarkus.hurricache.tls.cert-file=/path/to/client.pem   # mTLS, pair with key-file
quarkus.hurricache.tls.key-file=/path/to/client.key
quarkus.hurricache.tls.server-name=cache.internal
```

Injection:

```java
@Inject
HurriCacheClientInterface hurriCache;
```

### Health and Dev Services

- With `quarkus-smallrye-health` on the classpath a readiness check `HurriCache connection` is registered (smart mode reports topology discovery; standalone is up once constructed).
- Without any endpoint/mode configuration, dev and test mode start a standalone HurriCache container automatically (Dev Services) and wire `quarkus.hurricache.endpoint` to it. Disable with `quarkus.devservices.enabled=false`.

Native image (GraalVM) is not supported yet — the extension is JVM-only for now.
