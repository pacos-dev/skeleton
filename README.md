# Skeleton app

This project is a reference skeleton for building Java extensions that run inside the PacOS system.

The skeleton uses `org.pacos:pacos-plugin-parent` to inherit the supported Java/Spring/Vaadin baseline, PacOS BOM alignment, common `provided` dependencies, test libraries and Maven plugin defaults. Use the parent version published for the PacOS release that will load the plugin. The current development branch targets **Java 21**, **Spring Boot 4.2.0**, **Vaadin 25.4.0**, and the PacOS **3.8.0** BOM line.

## Maven dependency management

New plugins should start by inheriting the PacOS plugin parent. This avoids duplicating PacOS, Spring and Vaadin versions or listing every dependency supplied by the host runtime.

The parent is published with the matching PacOS release. In a separate plugin repository, it must be available from the PacOS Maven repository before building:

- Use the parent version matching the target PacOS runtime.
- Keep additional plugin-owned libraries in this project's POM; these are packaged with the plugin unless deliberately declared as `provided`.
- Do not add another PacOS BOM or Vaadin BOM import when the parent already manages them.
- Keep plugin-specific Maven executions and metadata (such as the plugin icon and resource copying) in the plugin POM.

## Developer workflow

The skeleton is both:

- a runnable local PacOS environment for extension development
- a packaging template for installing the resulting plugin JAR into an existing PacOS instance

Run the local application from `org.pacos.plugin.skeleton.Skeleton`.

When running the local Spring Boot application, PacOS uses its default server port `8086`. After startup, open:

`http://localhost:8086/desktop`

Start the application with Maven and set the PacOS working directory using the Spring Boot JVM arguments:

```bash
mvn spring-boot:run -Dspring-boot.run.jvmArguments="-DworkingDir=/opt/pacos"
```

Replace `/opt/pacos` with the directory you want PacOS to use. The default working directory is `/opt/skeleton`.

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

PacOS consumes that document when aggregating plugin API documentation.

## Run

For local development, run the `org.pacos.plugin.skeleton.Skeleton` application with:

```bash
mvn spring-boot:run -Dspring-boot.run.jvmArguments="-DworkingDir=/opt/pacos"
```

This starts the local Spring Boot environment.

HotSwap documentation:

https://vaadin.com/docs/latest/configuration/live-reload/hotswap-agent

## Package

Create an installable plugin JAR with:

```bash
mvn clean package
```

The artifact can then be installed through PacOS plugin management or provided by a configured Maven-compatible repository.

The PacOS 3.8.0 parent packages isolated runtime libraries under `META-INF/pacos/lib`. Platform-provided dependencies remain supplied by the host. The UI uses the Aura theme and PacOS compact grid styling.

## Frontend dependencies

The Maven build runs the Vaadin frontend preparation step. Generated frontend files are intentionally ignored by Git and should not be committed.

## Useful links

- Vaadin components: https://vaadin.com/docs/latest/components
- PacOS documentation: https://pacos.dev
- PacOS core: https://github.com/pacos-dev/pacos
- PacOS plugin skeleton: https://github.com/pacos-dev/skeleton
