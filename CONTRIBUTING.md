# Contributing to UniversalCraft

Thanks for helping improve UniversalCraft. It is experimental software that translates selected mods across Minecraft versions and loaders; a successful conversion does not guarantee that a mod behaves correctly in game.

## Before changing code

1. Read the root `README.md`, `STRUCTURE.md`, and the relevant documentation under `docs/`.
2. Check existing issues for the mod, Minecraft version, loader, and failure being addressed.
3. Keep third-party mod jars and generated conversion output out of commits. Do not redistribute translated copies of mods; their authors' licenses still apply.

UniversalCraft is a large, complex codebase with many cross-version interactions. Writing all changes by hand is impractical for large tasks or many blockers. For substantial work, we recommend coding agents such as Claude Code, Codex, or Antigravity. Review generated changes and verify the tests and runtime behavior before accepting them.

## Development setup

- Install a Java 25 JDK.
- Clone the repository and let Gradle resolve the dependencies required by the tasks you run.
- The repository has shared converter/API code in `src/`, runtime modules in `fabric-26/` and `fabric-112/`, and launcher integration in `loader/`.

## Making a change

- Prefer a shared fix when multiple mods or versions have the same failure.
- Keep server paths independent of client-only classes, and register client rendering code only on the client.
- Add focused tests for fixes and update documentation when user-visible behavior or setup changes.
- Avoid unrelated formatting or generated-file changes.
- Do not include credentials, personal data, local logs, game files, or third-party mod binaries.

## Verify your work

Run the tests for the module you changed, then run the full build when practical:

```powershell
./gradlew test
./gradlew build
```

On Windows, `gradlew.bat test` and `gradlew.bat build` are equivalent. Before calling a client build or mod set verified, run a complete client launch with `scripts/test-client-launch.ps1` against a disposable Prism instance containing that exact build and mod set. For example:

```powershell
& 'D:\universalcraft\.work\round50b\scripts\test-client-launch.ps1' -Instance 'UniversalCraft-smoke' -InstanceDirectory 'C:\MCInstances\UniversalCraft-smoke'
```

To include this launch in Gradle's `check` task, pass the disposable Prism instance settings:

```powershell
& 'D:\universalcraft\.work\round50b\gradlew.bat' check -PprismInstance=UniversalCraft-smoke -PprismInstanceDirectory='C:\MCInstances\UniversalCraft-smoke'
```

The check passes only after Fabric reports `CLIENT_STARTED`; conversion and unit tests alone do not cover class verification, static initialization, renderer setup, or other failures that happen during client startup. The script needs a local Prism Launcher installation and game assets, so it is a separate integration gate rather than part of the portable unit-test task. Some other integration checks require game files, a real server, or separate project scripts; describe those requirements and report exactly what you ran. For mod compatibility reports, name the mod version, target Minecraft version, and loader, and distinguish conversion from server startup and in-game testing.

## Report a problem

Open a GitHub issue with the mod name and version, target Minecraft version, source loader, expected behavior, and actual result. Attach the newest UniversalCraft conversion report and relevant log or crash report after checking them for usernames or other private data. Do not send compatibility problems to third-party mod authors as if they were responsible for UniversalCraft's translation.

## Pull requests

Explain the failure being fixed, the general behavior changed, and the tests or runtime checks performed. Keep each pull request focused and call out any version or loader that remains unverified.
