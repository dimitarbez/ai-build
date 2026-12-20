# AI Build server setup

This page describes **3.0.15**. For syntax, requirements and safety behavior, see the [command reference](commands.md).

## Build and install

1. From a checkout, run `./gradlew clean test shadowJar` on Linux/macOS or `gradlew.bat clean test shadowJar` in Windows Command Prompt (`.\gradlew.bat clean test shadowJar` in PowerShell). This builds `build/libs/ai-build-3.0.15.jar`. The source targets Java 17 and the Paper 1.20.1 API; use the Java version required by the server you actually run.
2. Back up the world and plugin config. Put **one** AI Build JAR in `plugins/`; take out the older AI Build JAR when upgrading. Restart Paper normally to load the plugin. Pending previews, active jobs and undo history do not survive restart.
3. Check the log for `AIBuild` enabling and run `/aibuild help` as an in-game operator. Use an empty staging area to try a simple offline preset before changing a live world.

The Stonegate presets have been smoke-tested on **Paper 26.1.2 build 7 with Java 25**. The compile API version is not a promise that every older Paper version or region-protection plugin has been tested. See [verification evidence](verification.md).

## Permissions

| Node | Default | What it grants |
|---|---|---|
| `aibuild.use` | Operators | Access to the plugin, including local presets, classification requests when enabled, help and job controls. |
| `aibuild.replace` | Operators | Start and confirm replacement previews. |
| `aibuild.ai` | Operators | Generate an original layout through the paid Freeform AI path. By itself this does not grant replacement. |

Grant only the permissions people need. **`aibuild.ai` gates freeform generation, not classification.** When an API key is configured, holders of `aibuild.use` can still trigger provider calls through `imagine` or unrecognized briefs. Keep `aibuild.use` restricted to trusted players on a server with a paid key, or omit the key for fully offline use.

## Optional OpenAI configuration

Players don't set their own key in chat. Give the Minecraft service an `OPENAI_API_KEY` environment variable, or set `openai.api_key` in the installed `plugins/AIBuild/config.yml` and restrict access to the file. A non-placeholder config key takes precedence over the environment; leave the config key empty to use the service environment. A ChatGPT subscription does not provide an API key or API quota. Never commit real keys. Restart after making changes.

- `openai.model`: classifier used by `imagine` and unrecognized briefs. Default: `gpt-4o-mini`.
- `openai.freeform_model`: original-layout generator. Default: `gpt-4o-mini`.
- Both settings expect model access under your API project and support for structured output in the Responses API. The names above are shipped defaults, not guarantees of provider availability.

## Installed configuration reference

The server creates `plugins/AIBuild/config.yml` on first startup. The tracked file lists [the shipped defaults](../src/main/resources/config.yml). Back up and compare config files when upgrading; old streaming/placement keys are not the Architect scheduler's controls.

| Setting | Default | Effective range or meaning |
|---|---:|---|
| `build.cooldown_seconds` | 15 | 0–3,600 s between build starts; provider requests have a separate minimum 15 s gate. |
| `build.forward_offset_blocks` | 3 | 2–12 blocks ahead in air-only mode; replacement always anchors at the player's position. |
| `architect.operations_per_tick` | 32 | 1–128 budgeted placement or undo operations per tick across jobs; the read-only preflight also has its own per-tick count and shares the wall-clock budget. |
| `architect.per_job_slice` | 12 | 1 to the global operation limit; caps writes per job per tick. Preflight may use more read operations. |
| `architect.tick_budget_micros` | 1,500 | 100–5,000 μs of soft scheduler time. A single Paper call or callback may run over this budget. |
| `architect.max_jobs` | 2 | 1–4 simultaneous jobs server-wide, one active job per player. |
| `architect.undo_histories` | 8 | 1–32 builders' histories retained in memory. Each contains a single latest build, not an undo stack. Undo captures the block and any contents immediately before each successful write. |

The preview uses only player-targeted particle packets and performs no world writes. Placement and undo use Bukkit placement/break events and physics-disabled block writes. Test third-party protections on your own disposable server before allowing replacement. Backups are still required for valuable worlds.

## Contributor checks

- `./gradlew test` runs the current offline tests; no paid API key is needed.
- [`tools/paper-smoke.cjs`](../tools/paper-smoke.cjs) is the current protocol smoke driver. Use only a disposable, loopback-only, offline-mode **flat** Paper **26.1.2** fixture; it modifies blocks near `(0,70,0)`. Preauthorize the synthetic operator `ArchitectQA`, set build cooldown to 0, leave provider keys unset, and install a `minecraft-protocol` version with 26.1.2 support in an isolated test directory. Run `MC_PROTOCOL=/absolute/path/to/node_modules/minecraft-protocol FIXTURE_PORT=25647 node tools/paper-smoke.cjs`.
- [`tools/DumpDesign.java`](../tools/DumpDesign.java) exports the actual local preset as ordered TSV. After building the JAR, from the repo root run `javac -cp build/libs/ai-build-3.0.15.jar -d /tmp/ai-build-blueprint tools/DumpDesign.java` then `java -cp /tmp/ai-build-blueprint:build/libs/ai-build-3.0.15.jar DumpDesign Christmas village 70x70x48` (POSIX classpath separator; use `;` on Windows).
- The older `test.sh` / `test-e2e.sh` and corresponding Make targets are legacy OpenAI integration scripts, not the offline test suite or proof of current in-game behavior. The [refactoring notes](../REFACTORING.md) are historical.

**Kafana smoke check:** On a clear, loaded site use `/aibuild kafana`, inspect the 28×24×12 outline, then confirm. Open the paired timber doors, interact with the smoker and a barrel, and test `/aibuild undo` before restarting. No OpenAI key is required.
