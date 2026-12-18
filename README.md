# AI Build · Architect

A Paper plugin for watching a detailed, compact building rise in front of you. Describe the building and its bounding dimensions. The architect compiles the layout locally, checks the site, then places the **actual blocks from the ground up**. The boss bar shows what is happening. No clipboard paste, paid key or world-editing dependency is required.

## Try it

Stand at floor level on a **clear, flat site**, facing into the build. You look toward the front entrance; the near edge starts three blocks ahead. Dimensions are **width × depth × height**, not XYZ. The dimensions bound the entire design, including eaves, towers and chimneys.

    /aibuild build a small alpine fort 21x19x12
    /aibuild desert cottage 13x11x10 with a garden
    /aibuild medieval watchtower 11x11x15
    /aibuild status
    /aibuild cancel
    /aibuild undo

| Family | Character | Default W×D×H | Accepted dimensions |
|---|---|---|---|
| Fort | Four crenellated towers, ladder hatches, open timber gate, arrow loops, courtyard market and supply stacks | 21×19×12 | Width/depth 17–31, height 10–24 |
| Cottage | Timber frame, glazed walls, gabled stair roof, workbench and masonry chimney | 13×11×10 | Width/depth 9–31, height 8–18 |
| Watchtower | Tall braced supports, access ladder, railed lookout and overhanging roof | 11×11×15 | Width/depth 9–17, height 11–24 |

**Styles:** medieval stone/spruce, alpine dark oak/deepslate, desert sandstone/acacia. Specify the palette in your prompt, or request a garden. Explicit dimensions take precedence. An unknown concept does not silently become an unrelated building. This is a curated set of scalable architectures, not an unrestricted Minecraft artist. It does not grade hills or find a terrain-safe foundation for you. Flying players can build floating structures.

## AI or offline?

Recognized requests are interpreted locally without an API key or network call. If the optional OpenAI key is set, `/aibuild imagine <brief>` or an unrecognized request invokes **one** background Responses API request with a strict, small schema: family, style, garden. Model text cannot choose commands, coordinates, arbitrary materials or override the player's explicit dimensions. The server never sends player identity, world data or coordinates, only the brief text. A recognized brief can fall back to its local design on timeout; without a supported family a failed interpretation is reported. Architecture and block ordering are deterministic after the brief is selected.

## Progress and safeguards

- **Drafting → Checking site → Building layer N/H.** Checking visits intended block positions only; zero blocks are placed in this stage. The placement bar counts confirmed world changes; it never reports invented AI percentages.
- Only authorized, online players can build; `aibuild.use` defaults to operators. The footprint must stay in loaded chunks, inside the world height and border. An occupied target stops the operation without replacing it. Include deliberate clearance around your build; the plugin does not clear interior air or vegetation.
- Server world access happens on the main thread. Jobs rotate through a single scheduler with count and wall-clock caps; checking can use spare operations, while placement is further limited per job. A single server/API call cannot be preempted. Limits reduce spikes; they do not promise that every tick finishes in budget.
- Placement fires a cancellable Bukkit placement event; undo fires a break event. Blocks edited by another player/plugin are not overwritten by undo. Test third-party region protection on your own staging server; plugins that depend on actual player packets, inventory or special hooks are not guaranteed.
- Cancel/disconnect stops future placement and retains the partial build for undo. Undo is per builder, last build only; retained histories are bounded and are cleared on plugin/server restart. An unloaded undo site pauses rather than intentionally loading chunks; return to that world and resume.
- Construction uses physics-disabled block writes. On a custom/protected or busy server, test it away from valuable builds first.

## Install & configure

1. Build with the Gradle wrapper: `./gradlew clean test shadowJar`. The artifact is `build/libs/ai-build-3.0.0.jar`. Plugin sources target Java 17 and Paper API 1.20.1; the local game smoke target is **Paper 26.1.2 on Java 25**. Use the Java version required by your Paper runtime.
2. Back up your server, place a **single** AI Build JAR in `plugins/`, then restart normally.
3. Optionally set `OPENAI_API_KEY` in the server environment or configure `openai.api_key` and `openai.model`. Recognized designs need neither. Do not put real keys in a repository.
4. Default limits: global 32 operations/tick, 12 placements per job/tick, 1,500 μs soft budget, two simultaneous jobs, eight player undo histories, 15-second build cooldown. Configure under `architect.*` and `build.*` in the shipped config. For an existing installation, old v2 model phases, material list and adaptive batch settings no longer govern the v3 compiler: the curated palettes and scheduler above replace them.

### Tests and evidence

`ArchitectTest` checks bounds and layer order at minimum/maximum sizes, distinct palettes, geometry, gate traversal, stairs, workshop, lookout access, model-output rejection and deterministic compilation. Existing regression tests remain in the tree. The legacy network-dependent E2E task is **not** evidence for the new designer. CI/ordinary offline requests do not require a paid provider call.

`tools/paper-smoke.cjs` drives a real protocol player against a disposable loopback-only flat Paper server (not a production world). Preauthorize offline player `ArchitectQA` as an operator, set cooldown to 0 and leave the provider key unset. Install `minecraft-protocol` with 26.1.2 support in an isolated test directory, then run `MC_PROTOCOL=/absolute/path/to/node_modules/minecraft-protocol FIXTURE_PORT=25647 node tools/paper-smoke.cjs`. This test intentionally edits a small volume around (0,70,0); use a new test world. It checks failure cases, updates during building, final world blocks, rotation and non-destructive undo. `tools/DumpDesign.java` exports the actual compiler output as ordered TSV if you want to inspect or render a blueprint.

### Build where you stand
Use `/aibuild replace small alpine fort 21x19x12`. The front edge starts at your position and the foundation starts one block below your feet. Review the area and changed-block count, step outside, and run `/aibuild confirm` within 60 seconds. This replaces ordinary existing blocks, including planks, and clears gaps in the bounded volume. Containers and other block entities, liquids, and world boundaries stop the preview. The normal command remains air-only. Use `/aibuild undo` before another build or server restart to restore original blocks.

Try `/aibuild replace Tuscan house 17x15x12 with a garden` for warm plaster, a clay-colored floor, brick roof, and a furnished sitting nook, kitchen, dining corner, and sleeping alcove.

### Large builds
Forts and houses can reach 101 × 101 × 48 blocks; watchtowers can reach 33 × 33 × 48. Large builds need loaded chunks and a clear site. Full-volume `replace` is capped separately at 100,000 site cells (width × depth × height) even if the blueprint itself is sparse. Use the normal command on a larger clear site. Large jobs place blocks progressively and can take several minutes.

### Christmas village
Run `/aibuild Christmas village 101x101x48` on a flat, clear site to build a decorated central spruce, market stalls, walk-in furnished igloos and an ice rink. Stand facing the intended entrance and keep nearby chunks loaded. The regular command is air-only; a large sparse village exceeds the dense `replace` limit. Use `/aibuild status`, `/aibuild cancel` or `/aibuild undo` as needed. A compact plan starts at 53×53×25. No API key is needed.
