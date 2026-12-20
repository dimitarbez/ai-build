# AI Build · Architect

A Paper plugin for watching a detailed, compact building rise in front of you. Describe the building and its bounding dimensions. The architect compiles the layout locally, checks and outlines the site, then places the **actual blocks from the ground up** after you confirm. The boss bar shows what is happening. Preset builds need no API key or world-editing dependency. Try `/aibuild prison` for a compact, two-story cell block with eight independent iron-door controls, a kitchen, an infirmary and climbable watchtowers. Use `/aibuild large prison` for the original sixteen-cell layout.

[Try it](#try-it) · [Preset gallery](#preset-gallery) · [Commands](docs/commands.md) · [Server setup](docs/server-setup.md) · [Verification](docs/verification.md)

> This branch describes 3.0.15. Servers on older versions have different confirmation behavior.
>
> Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

## Preset gallery

These renders show actual block layouts exported from AI Build. They are not AI concept images or in-game screenshots. Each command works offline on a clear, flat site.

### Christmas village

**Compact market · 70 × 70:** sixteen stalls, six furnished igloos, a decorated spruce, and a full ice rink within a tighter walk.

![Aerial preview of the compact 70 × 70 Christmas market](docs/presets/christmas-village.png)

`/aibuild Christmas village 70x70x48` · [Stalls at street level](docs/presets/christmas-market-70-street.png) · [Skating rink at night](docs/presets/christmas-market-70-night.png)

**Alpine showcase · 100 × 100:** the same attractions plus two alpine lodges, a woodcutters’ yard, a sleigh staging area, and a terrace by the rink.

![Aerial preview of the 100 × 100 alpine Christmas village](docs/presets/christmas-village-showcase.png)

`/aibuild Christmas village 100x100x48` · [Stalls at street level](docs/presets/christmas-market-100-street.png) · [Rink and tree at night](docs/presets/christmas-market-100-night.png)

### Alpine fort

![Stone fort with four crenellated towers, a timber entrance and an open courtyard](docs/presets/alpine-fort.png)

`/aibuild build a small alpine fort 21x19x12`

### Desert cottage

![Sandstone cottage with an acacia roof, chimney and two shrubs framing the entrance](docs/presets/desert-cottage.png)

`/aibuild desert cottage 13x11x10 with a garden`

### Bitola kafana

![Bitola kafana with a clay-tile hip roof, timber porch and vine-covered courtyard](docs/presets/bitola-kafana.png)

`/aibuild kafana` · **28×24×12.** A Macedonian courtyard tavern inspired by Bitola: follow the cobbled lane past the česma into a timber gallery, a warm dining hall with woven geometric kilims, a barrel bar and a musicians’ nook. Dine under the grape arbour or bring ingredients for the working smoker. Storage, the hearth and the jukebox are usable vanilla blocks; players supply food, fuel and music discs. [Inside the dining room](docs/presets/bitola-kafana-dining.png) · [Bar and woven rug](docs/presets/bitola-kafana-bar.png).

### Medieval watchtower

![Timber watchtower on a cobblestone base with braced posts and a covered lookout](docs/presets/medieval-watchtower.png)

`/aibuild medieval watchtower 11x11x15`

### Tuscan house

![Tuscan house with pale walls, dark timber, a terracotta-colored brick roof and shrubs by the entrance](docs/presets/tuscan-house.png)

`/aibuild Tuscan house 17x15x12 with a garden`

### Casa del Limone · Ligurian seaside villa

![Casa del Limone: waterfront courtyard, vine pergola, green shutters and copper-topped dormer](docs/presets/seaside-villa.png)

A pale apricot holiday home with green shutters, a tiled roof, a sea-facing loggia, a glass-tiled courtyard basin and a vine-trained pergola for dinner outside. Inside are a working galley, a reading nook and a double bedroom with its own balcony. The garden, roof overhangs and courtyard all fit the fixed 20×20 plot.

`/aibuild seaside villa` · 20×20×14 · offline, no API key. Face inland from the shore to put the entrance and terrace toward the water; the preset does not create an ocean. [Inside the living room](docs/presets/seaside-villa-living.png) · [Under the pergola](docs/presets/seaside-villa-terrace.png).

### Palazzo Civico • Italian town hall

![Palazzo Civico: white quartz facade, carved loggia and copper-capped clock tower](docs/presets/municipality.png)

`/aibuild municipality` · **33×31×25** · [Inside the council chamber](docs/presets/municipality-council.png)

White quartz masonry, fluted pillars and a copper clock cap frame the piazza. Walk through the double doors to the registry and planning counters. Behind them, the records office has usable barrels and a lectern; the east stairs lead to the council chamber and public gallery. The service bell rings, the workstations open, and players can fill their own records and books. No economy or government plugin is needed.

### Stonegate Prison

**Compact (35 × 43 × 19)**

![Compact Stonegate Prison with its brick cell block, copper trim and stone watchtowers](docs/presets/stonegate-prison-compact.png)

`/aibuild prison` · [Upper cell gallery](docs/presets/stonegate-prison-compact-gallery.png)

**Large (51 × 63 × 24)**

![Large Stonegate Prison with a stone gatehouse, four watchtowers and a brick cell block](docs/presets/stonegate-prison.png)

`/aibuild large prison` · [Upper cell gallery](docs/presets/stonegate-prison-gallery.png)

## Try it

Stand at floor level on a **clear, flat site**, facing into the build. You look toward the front entrance; the near edge starts three blocks ahead. Dimensions are **width × depth × height**, not XYZ. The dimensions bound the entire design, including eaves, towers and chimneys.

    /aibuild build a small alpine fort 21x19x12
    /aibuild desert cottage 13x11x10 with a garden
    /aibuild medieval watchtower 11x11x15
    /aibuild Christmas village 70x70x48
    /aibuild Christmas village 100x100x48
    /aibuild help
    /aibuild help presets
    /aibuild preview
    /aibuild confirm
    /aibuild status
    /aibuild cancel
    /aibuild undo

Choose **Confirm** in chat or type **/aibuild confirm** once everyone is outside the marked volume. The preview stays at the original location when you move or turn, and expires after 60 seconds. **/aibuild preview** shows the summary again; **/aibuild cancel** discards it without edits.

The **blue outline** marks outer bounds. Green dots show examples of new placements, gold dots show replacements, and red dots show clearances. The chat reports the check-time counts and outside coordinates. For replacement those counts are estimates: after confirmation the plugin reads the current state throughout the box. Only the requester sees the particles. Move closer to inspect more of a large site.

In-game help covers siting, previews, presets, AI and replacement. Help examples fill chat without running; the preview's Confirm and Cancel buttons act on that preview only.

| Family | Character | Default W×D×H | Accepted dimensions |
|---|---|---|---|
| Fort | Four crenellated towers, ladder hatches, open timber gate, arrow loops, courtyard market and supply stacks | 21×19×12 | Width/depth 17–101, height 10–48 |
| Ligurian seaside villa | Two furnished floors, loggia, pergola and coastal garden | 20×20×14 | Fixed |
| Cottage | Timber frame, glazed walls, gabled stair roof, workbench and masonry chimney | 13×11×10 | Width/depth 9–101, height 8–48 |
| Watchtower | Tall braced supports, access ladder, railed lookout and overhanging roof | 11×11×15 | Width/depth 9–33, height 11–48 |
| Christmas village | Decorated tree, market stalls, furnished igloos and an ice rink | 70×70×48 | Width/depth 53–101, height 25–48 |

**Styles:** medieval stone/spruce, alpine dark oak/deepslate, desert sandstone/acacia. Specify the palette in your prompt, or request a garden. Explicit dimensions take precedence. An unknown concept does not silently become an unrelated building. This is a curated set of scalable architectures, not an unrestricted Minecraft artist. It does not grade hills or find a terrain-safe foundation for you. Flying players can build floating structures.

## Presets and freeform AI

- **Presets:** ordinary recognized commands work offline. `/aibuild imagine <brief>` can use AI to classify a brief into an existing family; it does not invent the geometry.
- **Freeform:** `/aibuild ai seaside lighthouse with a balcony and furnished keeper's room 19x19x24` asks the model for an original block blueprint. The server sends only the supplied brief and dimensions to OpenAI. Keep private details out of the prompt. A failed or rejected model request does not fall back to a template or place blocks.
- Freeform supports W/D 5–41 and H 4–32, defaults to 21×21×16, and caps the result at 18,000 blocks. The model returns bounded cuboids using an allowlisted palette, not server commands; the plugin validates and orders the blocks before the site check, preview and confirmation that precede layer-by-layer placement. `/aibuild replace ai <brief>` additionally requires the usual full-volume confirmation.
- Freeform requires `aibuild.ai` (operators by default) and a paid OpenAI API project key on the server; ChatGPT sign-in or subscription does not supply one. Prefer passing `OPENAI_API_KEY` via the local server environment. The installed `plugins/AIBuild/config.yml` also accepts `openai.api_key` if file permissions restrict it to the server owner. Never paste a real key into chat or commit it. `openai.freeform_model` selects a model with structured-output support. Restart after setting the key.

## Progress and safeguards

- **Drafting → Checking site → Preview → Building layer N/H.** Checking visits the applicable positions only. There are no world edits until you confirm.
- Only authorized, online players can build; `aibuild.use` defaults to operators. The footprint must stay in loaded chunks, inside the world height and border. An occupied target stops the operation without replacing it. Include deliberate clearance around your build; the plugin does not clear interior air or vegetation.
- Server world access happens on the main thread. Jobs rotate through a single scheduler with count and wall-clock caps; checking can use spare operations, while placement is further limited per job. A single server/API call cannot be preempted. Limits reduce spikes; they do not promise that every tick finishes in budget.
- Placement fires a cancellable Bukkit placement event; undo fires a break event. Blocks edited by another player/plugin are not overwritten by undo. Test third-party region protection on your own staging server; plugins that depend on actual player packets, inventory or special hooks are not guaranteed.
- Cancel/disconnect stops future placement and retains the partial build for undo. Undo is per builder, last build only; retained histories are bounded and are cleared on plugin/server restart. An unloaded undo site pauses rather than intentionally loading chunks; return to that world and resume.
- Construction uses physics-disabled block writes. On a custom/protected or busy server, test it away from valuable builds first.

## Install & configure

1. Build with the Gradle wrapper: `./gradlew clean test shadowJar`. The artifact is `build/libs/ai-build-3.0.12.jar`. Plugin sources target Java 17 and Paper API 1.20.1; the WSL game smoke target is **Paper 1.21.11 on Java 21**. Use the Java version required by your Paper runtime.
2. Back up your server, place a **single** AI Build JAR in `plugins/`, then restart normally.
3. Optionally set `OPENAI_API_KEY` in the server environment or configure `openai.api_key` and `openai.model`. Recognized designs need neither. Do not put real keys in a repository.
4. Default limits: global 32 operations/tick, 12 placements per job/tick, 1,500 μs soft budget, two simultaneous jobs, eight player undo histories, 15-second build cooldown. Configure under `architect.*` and `build.*` in the shipped config. For an existing installation, old v2 model phases, material list and adaptive batch settings no longer govern the v3 compiler: the curated palettes and scheduler above replace them.

### Tests and evidence

`ArchitectTest` checks bounds and layer order at minimum/maximum sizes, distinct palettes, geometry, gate traversal, stairs, workshop, lookout access, model-output rejection and deterministic compilation. Existing regression tests remain in the tree. The legacy network-dependent E2E task is **not** evidence for the new designer. CI/ordinary offline requests do not require a paid provider call.

`tools/paper-smoke.cjs` drives a real protocol player against a disposable loopback-only flat Paper server (not a production world). Preauthorize offline player `ArchitectQA` as an operator, set cooldown to 0 and leave the provider key unset. Install `minecraft-protocol` with 26.1.2 support in an isolated test directory, then run `MC_PROTOCOL=/absolute/path/to/node_modules/minecraft-protocol FIXTURE_PORT=25647 node tools/paper-smoke.cjs`. This test intentionally edits a small volume around (0,70,0); use a new test world. It checks failure cases, no edits before confirmation, updates during building, final world blocks, rotation and non-destructive undo. `tools/DumpDesign.java` exports the actual compiler output as ordered TSV if you want to inspect or render a blueprint.

### Build where you stand
Use `/aibuild replace small alpine fort 21x19x12`. The front edge starts at your position and the foundation starts one block below your feet. Review the area and changed-block count, step outside, and run `/aibuild confirm` within 60 seconds. This replaces or clears the current blocks throughout the full box, including water, lava, bedrock and containers with items, even if the site changes after preview. World boundaries and protection vetoes still apply. Nearby fluids can flow outside the recorded edits. The normal command remains air-only. Use `/aibuild undo` before another build or server restart to restore original blocks.

Try `/aibuild replace Tuscan house 17x15x12 with a garden` for warm plaster, a clay-colored floor, brick roof, and a furnished sitting nook, kitchen, dining corner, and sleeping alcove.

### Large builds
Forts and houses can reach 101 × 101 × 48 blocks; watchtowers can reach 33 × 33 × 48. Large builds need loaded chunks and a clear site. Full-volume replacement is capped at 500,000 site cells, even if a blueprint is sparse. This includes the air space between village structures. Use the normal command on a larger clear site. Large jobs place blocks progressively and can take several minutes.

### Christmas village

Use **`/aibuild Christmas village`** for the default compact **70 × 70 × 48** village, or **`/aibuild Christmas village 100x100x48`** for the alpine showcase. Both include sixteen individually decorated market stalls, a central tree, six furnished igloos and an open skating rink. The dimensions include the ground layer, star and border scenery. No API key or resource pack is needed.

Pick a flat site, face into the build, and make sure every chunk in the footprint is loaded. The normal command is air-only: stand with your feet level with where you want the foundation. With **`/aibuild replace Christmas village 70x70x48`** (or `100x100x48`), the entrance starts where you stand and the floor is one block below your feet. Replacement covers the entire bounding box, including all unplanned space between and above structures, up to the previewed height. Step outside and use `/aibuild confirm` to begin. The preview warns about containers and fluids. Back up valuable worlds before confirming. Use `/aibuild status`, `/aibuild cancel`, or `/aibuild undo` as needed. Smaller legacy layouts remain available starting at `53x53x25`.

The gallery uses the same exported block plan in daylight and simulated night lighting. The preset never changes the server’s time of day.
