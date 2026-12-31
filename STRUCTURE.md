# Codebase structure

This guide maps a change to its home in the repository. Put behavior beside the code that owns it, and put tests in the matching module. Avoid duplicating shared logic in a runtime module when the converter or shared runtime can own it.

## Choose a location

| Change | Put it here | Examples |
| --- | --- | --- |
| Mod-file conversion, compatibility analysis, source-to-target mappings, command-line conversion, and public API | `src/main/java/dev/universalcraft/` | Parsers, remappers, data conversion, diagnostics, API code |
| Tests for root converter, API, and 1.21.10 runtime code | `src/test/java/` and `src/test/resources/` | JUnit tests and small checked-in fixtures |
| Minecraft 1.21.10 runtime integration | `src/main/java/` and `src/main/resources/` | Source-side Fabric runtime classes and mixin configurations |
| Minecraft 26.4 runtime behavior, including Forge/NeoForge shims and 26.4-specific mixins | `fabric-26/src/main/java/` and `fabric-26/src/main/resources/` | Target-specific code, mixin JSON, access widener, and `universalcraft/rules/` |
| Minecraft 26.4 module tests | `fabric-26/src/test/java/` and `fabric-26/src/test/resources/` | Tests for 26.4 shims, rules, and mixin registration |
| Legacy Minecraft 1.12.2 runtime support | `fabric-112/src/main/java/` and `fabric-112/src/main/resources/` | Java 8 runtime code and Fabric metadata |
| Loader, launch, installer, and server installer behavior | `loader/src/` | See the source-set map below |
| Loader tests | `loader/src/test/java/` and `loader/src/test/resources/` | Installer, translator, and packaging tests |
| User guides and operational instructions | `docs/` | Server setup and mod-writing guide |
| Small example mod for the UniversalCraft API | `examples/first-mod/` | Example source, metadata, and assets |
| Project-wide dependency, version, or Gradle module changes | Root `settings.gradle`, `build.gradle`, `gradle.properties`, or `gradle/` | Change the build layer that owns the setting |

## Loader source sets

The `loader` module has separate source sets because the game loader, installer, and dedicated-server checks run in different environments:

- `loader/src/main/java/` contains loader-side code. Its Gradle build also compiles selected shared packages from root `src/main/java/` (`dev/universalcraft/loader/**` and `dev/universalcraft/nativemod/**`). Put loader-specific code in this module; do not move shared converter code here just because the loader packages it.
- `loader/src/installer/java/` contains the standalone installer and server installer. The installer is built for Java 17.
- `loader/src/hostcheck/java/` contains the dedicated-server host-check test aid and its mixin configuration. It is not a released runtime component.
- `loader/src/prism/` contains Prism Launcher instance metadata, patches, and starter files packaged with the Prism distribution.

## Runtime and conversion resources

- `src/main/resources/` contains resources for the root module, including mixin configurations for the 1.21.10 runtime.
- `fabric-26/src/main/resources/universalcraft/rules/` contains transformation rules used when carrying code to 26.4. Add a rule next to the related existing rule set and add a test that proves the behavior.
- `fabric-26/src/main/resources/*.mixins.json` contains 26.4 mixin configurations. Keep client-only mixins in the client list and server-safe mixins in the appropriate common or server list.
- Module `fabric.mod.json` files describe runtime metadata for their respective Fabric integrations. Keep version expansion consistent with the module's Gradle build.

## Tests, build output, and generated files

Place tests beside the module that owns the behavior: root `src/test`, `fabric-26/src/test`, `fabric-112/src/test` (if present), or `loader/src/test`. Keep fixtures small, deterministic, and unrelated to private machine data.

Gradle output belongs in each module's `build/` directory; Gradle caches and downloaded game files belong in `.gradle/`. These are generated and should not be committed. Do not add downloaded Minecraft or mod jars, converted third-party mods, local server logs, or machine-specific test results to source folders.

## Build modules

The root Gradle project includes `fabric-26`, `fabric-112`, and `loader`. Use the module test task for a focused check and `gradlew build` for a full build. See [CONTRIBUTING.md](CONTRIBUTING.md) for the development and verification workflow.
