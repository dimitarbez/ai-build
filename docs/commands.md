# AI Build command reference

This guide describes **3.0.8**, the current implementation on `main`. The [3.0.9 village redesign](../README.md#christmas-village-redesign-preview) is an unreleased preview. Commands are run by a player **in game**, not from the server console.

## First build

1. Choose a flat, clear site. Face in the direction the build should extend. The entrance faces back toward you; rotation snaps to the nearest cardinal direction.
2. In normal mode, the center of the front edge starts **three blocks ahead** by default. The foundation is on the block layer containing your feet, typically the air layer above the natural ground. Normal mode only places into air and does not clear existing blocks or grade terrain.
3. Use `/aibuild alpine fort 21x19x12`. The size is **width × depth × height**, in whole blocks, including overhangs and the foundation. AI Build drafts the layout, checks the positions it needs, then places actual blocks bottom-up. Follow the boss bar or use `/aibuild status`.

All needed chunks must already be loaded, inside the world border and within build height. Walking a site may load nearby chunks, but large plots can still extend beyond loaded view distance. Stand clear of the build, especially for replacement and AI jobs.

## Command list

Every command requires `aibuild.use`. The listed permissions are additional. Operator defaults are described in [server setup](server-setup.md#permissions).

| Command | What it does | Additional permission |
|---|---|---|
| `/aibuild`, `/aibuild help` | Open the in-game guide. | None |
| `/aibuild help presets`, `/aibuild help site` | Show copyable examples and site/orientation guidance. | None |
| `/aibuild help replace`, `/aibuild help ai` | Show help for replacement or freeform AI. | `aibuild.replace` or `aibuild.ai`, respectively |
| `/aibuild <brief>` | Build a matching preset; recognized briefs are handled locally. | None |
| `/aibuild imagine <brief>` | Interpret the brief as an existing preset; does not create new geometry. See [AI and offline modes](#ai-and-offline-modes). | None |
| `/aibuild ai <brief>` | Request a new, bounded design from the configured OpenAI model. | `aibuild.ai` |
| `/aibuild replace <brief>` | Preview replacements before building. Accepts a preset, `imagine <brief>`, or `ai <brief>`. | `aibuild.replace`; also `aibuild.ai` for freeform |
| `/aibuild confirm` | Start your active replacement preview within 60 seconds. | `aibuild.replace` |
| `/aibuild status` | Show the current job or say no build is active. | None |
| `/aibuild cancel` | Stop your current job or discard the preview. Disconnecting also stops work. Use undo to reverse already placed blocks. | None |
| `/aibuild undo` | Reverse your latest recorded build in its original world. | None |

Tab completes the main verbs and the available `help` topics. Clicking a help example fills the chat field on clients that support suggest-command; it does **not** run the command.

## Offline presets and sizes

One explicit size takes precedence over defaults. Use `21x19x12` or `21×19×12`. Width and depth each follow the bounds in the table.

| Preset | Default W×D×H | Accepted W/D; H | Example |
|---|---:|---|---|
| Fort | 21×19×12 | 17–101; 10–48 | `/aibuild alpine fort 21x19x12` |
| Cottage | 13×11×10 | 9–101; 8–48 | `/aibuild Tuscan house 17x15x12 with a garden` |
| Watchtower | 11×11×15 | 9–33; 11–48 | `/aibuild medieval watchtower 11x11x15` |
| Christmas village | 70×70×48 | 53–101; 25–48 | `/aibuild Christmas village 70x70x48` |

- **Fort:** fort, fortress, castle, stronghold or keep.
- **Cottage:** cottage, cabin, house, lodge or chalet. Try a desert cottage for sandstone/acacia or a Tuscan house for brick roofing and a furnished interior.
- **Watchtower:** tower, watchtower or lookout.
- **Christmas village:** Christmas village/market/tree, Xmas village/market/tree, winter village/market, holiday village/market. Use an explicit size to change the footprint. 3.0.8 already accepts `100x100x48` and `101x101x48`; these use its existing geometry, not the redesigned 3.0.9 showcase.

Medieval, alpine and desert select supported palettes; Tuscan is designed for cottages. `with a garden` adds plants where the preset supports them. `no garden`, `without a garden` and `bare` disable that option. Without a size, `large` or `grand` adds 4 to width/depth and 2 to height for non-winter presets. The winter preset always uses its own palette.

## Replace and undo

```text
/aibuild replace Tuscan house 17x15x12 with a garden
/aibuild confirm
/aibuild undo
```

1. In replacement mode, the center of the front edge starts where you stood and the foundation starts **one block below your feet**.
2. Read the coordinates, number of blocks to overwrite and number to clear. **The preview changes nothing.** Step outside the previewed volume; other non-spectator players must also be out. Run `/aibuild confirm` within 60 seconds or cancel.
3. Replacement normally checks and can clear the whole bounding volume (including gaps) up to **100,000 site cells**, not 100,000 placements. Christmas village checks only the planned ground and structures plus two blocks of walking clearance above the ground. It does **not** clear all the space above and around the buildings.
4. Chests and other block entities, liquids or waterlogged blocks, certain protected blocks (e.g. bedrock), and world limits stop the preview. If the checked site changes before a cell is processed, the job can stop partway through. Undo before retrying, and use a backup for valuable areas.
5. Undo retains one recent build per builder, including partial placement after cancel, and is bounded across builders. It restores matching blocks only, leaves later player/plugin changes and protection-denied edits alone, and is lost on a server/plugin restart or superseded by a later build with changes. If undo pauses for unloaded chunks or a player in the way, return to the loaded area, clear the footprint and run `/aibuild undo` again.

## AI and offline modes

| Mode | What happens |
|---|---|
| Recognized `/aibuild <brief>` | Compiles locally. No OpenAI key or request is needed. |
| `imagine` or an unrecognized plain brief | When OpenAI is configured, sends the brief for classification into one of the four preset families. A failed classification can fall back to a locally recognized preset; unknown briefs may be rejected. Without a key, recognized `imagine` briefs still work locally. |
| `ai` | Requires a key and `aibuild.ai`. Asks for new geometry; never silently falls back to a preset. Default **21×21×16**, W/D **5–41**, H **4–32**, at most **160 cuboid operations** and **18,000 placed design blocks**. |

For a new layout, try `/aibuild ai seaside lighthouse with a balcony and furnished keeper's room 19x19x24`. Freeform sends the brief and requested dimensions to the OpenAI Responses API; classification sends the prompt text. Neither sends world coordinates or runs model-supplied commands. Avoid putting private details in a prompt. The two model settings and provider-access caveat are in [server setup](server-setup.md#optional-openai-configuration).

## Troubleshooting

| Message or symptom | What to do |
|---|---|
| Site occupied | Pick a clear site or explicitly preview a replacement. Normal builds do not flatten terrain or clear vegetation. |
| Unloaded chunk, world height or border | Choose a smaller footprint or a fully loaded, in-bounds site with room above the foundation. The plugin does not load chunks for you. |
| No local match | Start with `/aibuild help presets`. Without an API key, use a recognized family name. |
| Builder busy or build cooldown | Use `status` or `cancel`; otherwise wait. The default build cooldown is 15 seconds after placement starts. Optional provider requests also have a separate throttle. |
| No replacement preview or someone is inside | Run the replacement command again if the preview expired; otherwise have everyone step outside and confirm before it expires. |
| AI mode needs a key, provider denied, or quota exhausted | Ask an operator to check the service configuration, project quota and model access. Use an offline preset if you want to keep building. |
