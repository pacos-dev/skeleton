# Skeleton app

This project is a reference skeleton for building Java extensions that run inside the PacOS system.

The skeleton uses `org.pacos:pacos-plugin-parent` to inherit the supported Java/Spring/Vaadin baseline, PacOS BOM alignment, common `provided` dependencies, test libraries and Maven plugin defaults. Use the parent version published for the PacOS release that will load the plugin. The current development branch targets **Java 21**, **Spring Boot 4.2.0**, **Vaadin 25.4.0**, and the PacOS **3.8.0** BOM line with experimental Isolated V2 packaging from the local #180 platform branch (target release 3.9).

## Maven dependency management

The POM inherits `pacos-plugin-parent:3.8.0`. `.mvn/maven.config` enables its `isolated-plugin-package` profile for ordinary `mvn package`, `verify` and `install` commands. The parent runs `pacos-plugin-packaging` and builds one JAR with `META-INF/pacos/plugin-classpath.json` and original private JARs under `META-INF/pacos/lib/`. No Shade or manual library copying is needed in the plugin POM.

Declare additional plugin-owned libraries with normal Maven `compile` or `runtime` scope. The platform supplies and versions its technology stack. Shared contracts use host class identity; isolated platform libraries such as Spring and Flyway retain plugin-local class definitions without being bundled in the plugin. The parent supplies common compile-time dependencies. The packaging catalog excludes platform-owned artifacts, including transitive dependencies. `vaadin-dev` uses provided scope and is excluded by the central development-only packaging catalog. It is not part of the distributable plugin.

Build against the parent matching the target platform. V2 does not require exact shared dependency GAVs in its descriptor; binary compatibility still needs to be verified against the target runtime.

## Run locally

The skeleton starts a local PacOS application with the example plugin mounted. This is different from installing the packaged plugin into an existing PacOS instance.

Use Java 21 and Maven. For the unreleased V2 branch, install the matching platform artifacts first (see **Package and local install** below).

```bash
mvn spring-boot:run -Dspring-boot.run.jvmArguments="-DworkingDir=$HOME/.pacos-skeleton"
```

Open [http://localhost:8086/desktop](http://localhost:8086/desktop) and complete the initial setup if required. The working directory must be writable; use a separate directory for development.

In IntelliJ IDEA, reload the Maven project and run `org.pacos.plugin.skeleton.Skeleton` with the desired `-DworkingDir` VM option.

The provided dependency makes `vaadin-dev` available to the local launcher without adding it to the distributable plugin. No additional Maven profile is required.

Use `mvn clean verify` to build and test the distributable plugin.

[Vaadin HotSwap documentation](https://vaadin.com/docs/latest/configuration/live-reload/hotswap-agent)

## Spring configuration

PacOS scans the plugin configuration entry point:

`org.pacos.plugin.<your.module.name>.config`

The skeleton contains `SkeletonPackageScanning`, which explicitly selects the plugin backend and UI configuration packages.

Use constructor injection for Spring dependencies.

## Project structure

```text
org.pacos.plugin.skeleton
├── config       Spring, database, Flyway and OpenAPI integration
├── backend      Services, persistence, REST and variable providers
├── security     Plugin permissions
├── system       Plugin-local events and system coordination
└── view         PacOS desktop windows and settings UI
```

Remove example packages that your plugin does not need.

## Supported extension points

The skeleton demonstrates the current PacOS extension model:

- `WindowConfig` + prototype `DesktopWindow` for desktop applications
- `SettingTab` for settings pages
- `Permission` for plugin actions and access rules
- `VariableProvider` for plugin variables and scopes
- `PluginListener` for plugin lifecycle events
- `ExecutableBlock` for automation integrations
- Spring MVC controllers and OpenAPI for REST APIs
- Vaadin `RequestHandler` when custom resource handling is required

See the PacOS developer documentation for the contract of each extension.

## Static resources

Place plugin resources under:

`src/main/resources/META-INF/resources/`

The skeleton also copies frontend source assets into the generated `META-INF/resources/frontend` directory during the Maven build.

## Database

The skeleton uses an independent plugin datasource, JPA entity manager and transaction manager.

Flyway migrations are stored under:

`src/main/resources/db/migration/skeleton`

Use a unique property prefix, persistence-unit name and migration location for a real plugin.

## Automation and API permissions

Automation blocks implement `org.pacos.base.automation.ExecutableBlock`. A stable `BlockMetadata.blockType()` identifies a block, and `BlockFormHandler.beanClass()` identifies its form model. The example block publishes `todo_id`. The `/plugin/skeleton/alive` handler requires the API-scoped `skeleton.api.alive` permission. PacOS permits public access only to the OpenAPI documentation handler.

## API documentation

The skeleton exposes a sample REST API under the plugin namespace:

`/plugin/skeleton/alive`

OpenAPI documentation is generated for the sample API and is bundled into the plugin as:

`/v3/api-docs.json`

PacOS consumes that document when aggregating plugin API documentation. The public endpoint is `/plugin/skeleton/v3/api-docs`; annotate its handler with `@PublicApiDocumentation`. Business endpoints retain their API permission requirements.

### Verify the packaged API documentation

`OpenAPIGeneratorTest` generates the specification during the test phase. `SwaggerContractIT` verifies the final plugin JAR after packaging, using the shared `org.pacos.testsupport.api.SwaggerContract` helper from `pacos-test-support`.

Enable the parent Failsafe profile in `.mvn/maven.config` (already configured in this skeleton):

```text
-Dpacos.swagger.contract=true
```

Run `mvn clean verify` in CI. The contract starts the isolated plugin in a minimal host context and sends an unauthenticated GET through the PacOS request filter. It requires HTTP 200, JSON content, an OpenAPI 3 version and a non-empty `paths` object. The skeleton also verifies that a copy of the JAR without the specification is rejected with HTTP 404. The runtime is stopped after each check.

For another API-enabled plugin, add a Failsafe test using the shared helper:

```java
class SwaggerContractIT {
    @TempDir
    Path workingDirectory;

    @Test
    void whenCallDocumentationFromPackagedPluginThenReturnOpenApiSpecification() throws Exception {
        SwaggerContract.verify(Path.of(System.getProperty("pacos.swagger.artifact")), workingDirectory);
    }
}
```

Use JUnit Jupiter's `Test` and `TempDir`, `java.nio.file.Path`, and `org.pacos.testsupport.api.SwaggerContract`. This is a packaged-runtime smoke test, not a complete OpenAPI schema validator or browser E2E test. `mvn test` alone does not execute Failsafe.

## Package and local install

First install the matching PacOS platform artifacts, parent POM, BOM and `pacos-plugin-packaging` from the PacOS source branch into the local Maven repository. From the PacOS repository:

```bash
mvn -pl pacos-plugin-packaging,pacos-plugin-parent,pacos-test-support -am install -DskipTests
```

Then, from this repository:

```bash
mvn clean verify
mvn install
```

`target/skeleton-3.4-SNAPSHOT.jar` is the single installable artifact. Install it through PacOS plugin management. `mvn install` only installs it in the local Maven repository; it does not deploy to a remote Nexus. A first switch from legacy packaging should use `clean` to remove old build output. Later packages should also work without `clean`.

If validation rejects the JAR, check that the host supplies the required platform artifacts, that every private library is present with the descriptor's SHA-256, and that no shared class or duplicate private class is bundled. A missing private library often means it was left as `provided`; a test library in the bundle usually means its scope is wrong. The host rejects a malformed V2 descriptor without falling back to V1.

## Frontend dependencies

The Maven build runs the Vaadin frontend preparation step. Generated frontend files are intentionally ignored by Git and should not be committed.

## Useful links

- Vaadin components: https://vaadin.com/docs/latest/components
- PacOS documentation: https://pacos.dev
- PacOS core: https://github.com/pacos-dev/pacos
- PacOS plugin skeleton: https://github.com/pacos-dev/skeleton
