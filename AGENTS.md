# Guidance for coding agents

## Project overview

UniversalCraft translates selected Minecraft mods across game versions and loaders. Read the root `README.md` and `STRUCTURE.md` before changing behavior, and read the relevant module's existing code and tests before editing it.

## Repository layout

- `src/`: shared converter and API code.
- `fabric-26/`: runtime integration for Minecraft 26.4.
- `fabric-112/`: legacy runtime integration for Minecraft 1.12.2.
- `loader/`: launcher and installer integration.
- `docs/`: user and developer documentation.
- `examples/`: example mods using the UniversalCraft API.

## Change guidelines

- UniversalCraft is a large, complex codebase with many cross-version interactions. Writing all changes by hand is impractical for large tasks or many blockers. For substantial work, we recommend coding agents such as Claude Code, Codex, or Antigravity. Review their changes and verify tests and runtime behavior before accepting them.
- Prefer a general compatibility rule or shared shim when it solves a class of mod failures. Do not special-case one mod unless the behavior is truly mod-specific.
- Keep dedicated-server code free of client-only Minecraft classes. Keep client mixins and rendering hooks registered on the client only.
- Add or update focused tests for behavior changes. Use existing test conventions and fixtures.
- Preserve source mod files. Do not commit game jars, converted third-party mods, credentials, local logs, or generated build output.
- Respect the project license and the licenses in `THIRD-PARTY.md`. Do not redistribute translated copies of third-party mods.
- Keep changes focused. Do not push, publish releases, or modify deployment targets unless the project owner explicitly asks.

## Build and verification

- Use Java 25 to run the Gradle build. Java sources are compiled with the release level configured by each module.
- Run the relevant Gradle test task for the module you changed, then run `gradlew build` when practical.
- Runtime conversion or server-start checks are separate from unit tests. For client changes and mod compatibility claims, run `scripts/test-client-launch.ps1` against the exact client build and mod set; require its `CLIENT_STARTED` marker. State clearly which checks ran and which did not.
- Do not claim a mod works from conversion alone; distinguish conversion, server startup, and in-game behavior.
