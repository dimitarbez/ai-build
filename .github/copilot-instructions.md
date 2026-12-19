# AI Build repository guide

The installed plugin entry point is [ArchitectPlugin.java](../src/main/java/com/example/aibuild/architect/ArchitectPlugin.java), as registered in [plugin.yml](../src/main/resources/plugin.yml). Use the [command reference](../docs/commands.md) and [server setup](../docs/server-setup.md) for current behavior. [Refactoring notes](../REFACTORING.md) describe the legacy generator, not the current runtime.

## Current architecture

- [Design.java](../src/main/java/com/example/aibuild/architect/Design.java) parses the preset family, optional palette and dimensions. [Blueprint.java](../src/main/java/com/example/aibuild/architect/Blueprint.java) and [WinterVillage.java](../src/main/java/com/example/aibuild/architect/WinterVillage.java) generate deterministic block plans without world access. Coordinates are local, W×D×H, with the front at local north.
- [BriefPlanner.java](../src/main/java/com/example/aibuild/architect/BriefPlanner.java) optionally classifies descriptions into preset families. [FreeformPlanner.java](../src/main/java/com/example/aibuild/architect/FreeformPlanner.java) calls the Responses API for bounded cuboid operations, validates materials and limits, and compiles an original plan. Ordinary recognized presets do not need a key.
- Architect jobs plan asynchronously. World checks, events, block-state rotation, placement, and undo run on the Paper main thread with bounded work per tick. Do not move world access to a worker. Rotation must transform both the position and its block state.
- [PlacementPolicy.java](../src/main/java/com/example/aibuild/architect/PlacementPolicy.java) builds replacement footprints. Keep normal placement air-only and preview read-only. Replacement requires confirmation and rechecks the observed state before writing. Winter coverage is sparse by design. Preserve partial undo, protected blocks and later edits.
- [BuildHelp.java](../src/main/java/com/example/aibuild/architect/BuildHelp.java) and the entry point supply the permission-aware in-game help and completion. Match user-visible changes there, in the command guide, and in corresponding tests.

## Build and tests

- `./gradlew test shadowJar` runs the offline test suite and builds `build/libs/ai-build-<version>.jar`. For release work, align the Gradle artifact version and the embedded `plugin.yml` version and verify the built JAR.
- [Verification notes](../docs/verification.md) document the tested runtime. Use [the protocol driver](../tools/paper-smoke.cjs) only against a disposable, loopback flat world as described in [server setup](../docs/server-setup.md#contributor-checks). Do not assume a compile-time API target is a verified server version.
- The [tracked config](../src/main/resources/config.yml) defines current keys. Keep credentials out of Git, tests, fixtures and logs. Offline checks must not depend on a paid provider call.
