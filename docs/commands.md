# AI Build command reference

This guide describes **3.0.15**. Earlier server installations may use a different confirmation workflow. Commands are run by a player **in game**, not from the server console.

## First build

1. Choose a flat, clear site. Face in the direction the build should extend. The entrance faces back toward you; rotation snaps to the nearest cardinal direction.
2. In normal mode, the center of the front edge starts **three blocks ahead** by default. The foundation is on the block layer containing your feet, typically the air layer above the natural ground. Normal mode only places into air and does not clear existing blocks or grade terrain.
3. Use `/aibuild alpine fort 21x19x12`. The size is **width × depth × height**, in whole blocks, including overhangs and the foundation. AI Build drafts the layout, checks the site, and shows a player-only outline. Review the counts, step outside, and use the chat Confirm button or `/aibuild confirm` within 60 seconds. The same site then builds from the bottom up.

All needed chunks must already be loaded, inside the world border and within build height. Walking a site may load nearby chunks, but large plots can still extend beyond loaded view distance. Stand clear of the build and keep other non-spectator players clear too.

## Command list

Every command requires `aibuild.use`. The listed permissions are additional. Operator defaults are described in [server setup](server-setup.md#permissions).

| Command | What it does | Additional permission |
|---|---|---|
| `/aibuild`, `/aibuild help` | Open the in-game guide. | None |
| `/aibuild help presets`, `/aibuild help site` | Show copyable examples and site/orientation guidance. | None |
| `/aibuild help preview` | Explain the outline, block counts and controls. | None |
| `/aibuild help replace`, `/aibuild help ai` | Show help for replacement or freeform AI. | `aibuild.replace` or `aibuild.ai`, respectively |
| `/aibuild <brief>` | Preview a matching preset; recognized briefs are handled locally. | None |
| `/aibuild imagine <brief>` | Interpret the brief as an existing preset; does not create new geometry. See [AI and offline modes](#ai-and-offline-modes). | None |
| `/aibuild ai <brief>` | Request a new, bounded design from the configured OpenAI model. | `aibuild.ai` |
| `/aibuild replace <brief>` | Preview replacements before building. Accepts a preset, `imagine <brief>`, or `ai <brief>`. | `aibuild.replace`; also `aibuild.ai` for freeform |
| `/aibuild preview` | Redisplay your pending preview summary and controls. | None |
| `/aibuild confirm` | Start your checked build within 60 seconds. | Same permissions as its original brief |
| `/aibuild status` | Show the current job or say no build is active. | None |
| `/aibuild cancel` | Stop your current job or discard the preview. Disconnecting also stops work. Use undo to reverse already placed blocks. | None |
| `/aibuild undo` | Reverse your latest recorded build in its original world. | None |

Tab completes the main verbs and the available `help` topics. Clicking a help example fills the chat field on clients that support suggest-command; it does **not** run the command. Preview Confirm and Cancel buttons act on that preview only.

## Offline presets and sizes

One explicit size takes precedence over defaults. Use `21x19x12` or `21×19×12`. When a row gives separate width and depth bounds, supply each individually.

| Preset | Default W×D×H | Accepted W/D; H | Example |
|---|---:|---|---|
| Fort | 21×19×12 | 17–101; 10–48 | `/aibuild alpine fort 21x19x12` |
| Cottage | 13×11×10 | 9–101; 8–48 | `/aibuild Tuscan house 17x15x12 with a garden` |
| Ligurian seaside villa | 20×20×14 | Fixed | `/aibuild seaside villa` |
| Palazzo Civico (municipality) | 33×31×25 | Fixed | `/aibuild municipality` |
| Stonegate Prison | 35×43×19 | W 35–65, D 43–77; H 19–32 | `/aibuild prison` |
| Bitola kafana | 28×24×12 | Fixed | `/aibuild kafana` |
| Watchtower | 11×11×15 | 9–33; 11–48 | `/aibuild medieval watchtower 11x11x15` |
| Christmas village | 70×70×48 | 53–101; 25–48 | `/aibuild Christmas village 70x70x48` |

- **Fort:** fort, fortress, castle, stronghold or keep.
- **Cottage:** cottage, cabin, house, lodge or chalet. Try a desert cottage for sandstone/acacia or a Tuscan house for brick roofing and a furnished interior.
- **Ligurian seaside villa:** `seaside villa`, `coastal villa` or `Casa del Limone`. A furnished two-story Italian home, balcony, pergola and courtyard. Its 20×20 footprint includes the landscaping. Face inland to turn the terrace toward the sea. Normal preview, confirm, replace and undo behavior applies. Explicit `20x20` and `20x20x14` are accepted.
- **Palazzo Civico:** use `municipality`, `city hall`, `town hall`, `municipal hall`, `municipal building`, `civic hall` or `palazzo civico`. The building uses white quartz masonry with a patinated copper clock cap. The ground-floor public desks and records office have step-free access; the east staircase leads to the furnished council chamber. The bell, working storage and workstations are vanilla mechanics, not a voting, economy or permissions system.
- **Stonegate Prison:** prison, penitentiary, jail or gaol. The default has eight furnished cells, two floors, an intake gatehouse with a bell, four corner lookouts, service yards, a refectory, and an infirmary. The original `/aibuild large prison` is **51×63×24** and has sixteen cells. Custom designs smaller than 43 blocks wide, 55 deep, or 22 high use the compact floor plan. Corridor levers toggle individual iron doors; the timber gates are opened by hand. Supplies arrive empty: players can use the vanilla beds, barrels, cooker and brewing stand. It is a role-play build, not player moderation or a region lock.
- **Bitola kafana:** `kafana`, `Macedonian tavern`, `кафана` or `кафеана`. The courtyard, fountain basin and grape arbour are included in the footprint. The hall has a playable jukebox and note block, usable storage, smoker, furnace and crafting table. No supplied loot, music discs or custom entities.
- **Watchtower:** tower, watchtower or lookout.
- **Christmas village:** Christmas village/market/tree, Xmas village/market/tree, winter village/market, holiday village/market. Use an explicit size to change the footprint. Choose the compact `70x70x48` or alpine `100x100x48` layout. Both contain the market stalls, tree, igloos and ice rink.

Medieval, alpine and desert select supported palettes; Tuscan is designed for cottages. `with a garden` adds plants where the preset supports them. `no garden`, `without a garden` and `bare` disable that option. Without a size, `large` or `grand` adds 4 to width/depth and 2 to height for forts, cottages and watchtowers; for a prison it selects the original 51×63×24 variant. The seaside villa, municipality, kafana, Stonegate Prison and winter village each use their own palette.

## Replace and undo

```text
/aibuild replace Tuscan house 17x15x12 with a garden
/aibuild confirm
/aibuild undo
```

1. In replacement mode, the center of the front edge starts where you stood and the foundation starts **one block below your feet**.
2. Read the coordinates and counts for new, replaced and cleared blocks. Blue particles show general bounds; green, gold and red dots sample those three effects in the affected positions. Move closer to inspect large plots, or use the counts and coordinates if particles are hard to see. **The preview changes nothing.** Step outside the previewed volume; other non-spectator players must also be out. Run `/aibuild confirm` within 60 seconds or cancel.
3. Replacement checks the entire bounding volume up to **500,000 cells**, not 500,000 placements. Unplanned positions are cleared, even between the Christmas market structures and above the walking space inside the previewed height.
4. Replacement can remove chests and their contents, bedrock, water, lava and waterlogged blocks. Use a world backup first. The preview’s counts are estimates. Edits must pass protection events and stay within loaded chunks and world limits. Outside fluids can flow back or spread. In 3.0.14, confirmation authorizes replacement in the entire marked box, not just the states seen in preview. If someone adds or edits blocks after the preview, the current block is replaced or cleared when the job reaches it. Protection vetoes and edits made by protection callbacks still stop the job.
5. Undo retains one recent build per builder, including partial placement after cancel, and is bounded across builders. It restores matching blocks only, leaves later player/plugin changes and protection-denied edits alone, and is lost on a server/plugin restart or superseded by a later build with changes. Undo can restore captured block-entity contents but not fluid flow outside its recorded changes. If undo pauses for unloaded chunks or a player in the way, return to the loaded area, clear the footprint and run `/aibuild undo` again.

## AI and offline modes

| Mode | What happens |
|---|---|
| Recognized `/aibuild <brief>` | Compiles locally. No OpenAI key or request is needed. |
| `imagine` or an unrecognized plain brief | When OpenAI is configured, sends the brief for classification into one of the five preset families. A failed classification can fall back to a locally recognized preset; unknown briefs may be rejected. Without a key, recognized `imagine` briefs still work locally. |
| `ai` | Requires a key and `aibuild.ai`. Asks for new geometry; never silently falls back to a preset. Default **21×21×16**, W/D **5–41**, H **4–32**, at most **160 cuboid operations** and **18,000 placed design blocks**. |

For a new layout, try `/aibuild ai seaside lighthouse with a balcony and furnished keeper's room 19x19x24`. Freeform sends the brief and requested dimensions to the OpenAI Responses API; classification sends the prompt text. Neither sends world coordinates or runs model-supplied commands. Avoid putting private details in a prompt. The two model settings and provider-access caveat are in [server setup](server-setup.md#optional-openai-configuration).

## Troubleshooting

| Message or symptom | What to do |
|---|---|
| Site occupied | Pick a clear site or explicitly preview a replacement. Normal builds do not flatten terrain or clear vegetation. |
| Unloaded chunk, world height or border | Choose a smaller footprint or a fully loaded, in-bounds site with room above the foundation. The plugin does not load chunks for you. |
| A server plugin vetoed placement or denied build permission | The server has blocked this placement; `/aibuild undo` reverses earlier writes where allowed. Pick an allowed site or ask an administrator to check the server log. `replace` does not bypass protections. |
| No local match | Start with `/aibuild help presets`. Without an API key, use a recognized family name. |
| Builder busy or build cooldown | Use `status` or `cancel`; otherwise wait. The default build cooldown is 15 seconds after placement starts. Optional provider requests also have a separate throttle. |
| No preview, expired, or someone is inside | Re-run the original build command if the preview expired; otherwise have everyone step outside and confirm before it expires. |
| AI mode needs a key, provider denied, or quota exhausted | Ask an operator to check the service configuration, project quota and model access. Use an offline preset if you want to keep building. |
