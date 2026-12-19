# AI Build · Architect

A Paper plugin for watching a detailed, compact building rise in front of you. Describe the building and its bounding dimensions. The architect compiles the layout locally, checks the site, then places the **actual blocks from the ground up**. The boss bar shows what is happening. Preset builds need no API key or world-editing dependency.

[Quick start](#quick-start) · [Command reference](docs/commands.md) · [Server setup](docs/server-setup.md) · [Preset gallery](#preset-gallery) · [Christmas village previews](#christmas-village-redesign-preview)

> Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

<a id="try-it"></a>

## Quick start

[Build and install the plugin](docs/server-setup.md#build-and-install) on Paper. As an operator in game, stand at a clear, flat site and face into the build. The front starts three blocks ahead by default. Sizes are **width × depth × height**.

```text
/aibuild help
/aibuild help presets
/aibuild alpine fort 21x19x12
/aibuild Christmas village 70x70x48
/aibuild status
```

| I want to… | Use |
|---|---|
| Build a preset without a key | `/aibuild <brief>` |
| Preview replacing existing blocks | `/aibuild replace <brief>`, step outside, then `/aibuild confirm` |
| Stop or reverse a build | `/aibuild cancel` or `/aibuild undo` |
| Match a description to a known design | `/aibuild imagine <brief>` |
| Generate a new design with the optional OpenAI key | `/aibuild ai <brief>` |

The [command reference](docs/commands.md) gives all defaults, example sizes, permission requirements, placement rules and troubleshooting. Normal mode is air-only. [Read the replacement and undo rules](docs/commands.md#replace-and-undo) before using it near an existing build.

## Christmas village redesign preview

Two redesigned layouts from the locally tested **AI Build 3.0.9** candidate. Both preserve 16 themed stalls, six furnished igloos, the decorated tree, and an unobstructed ice rink. These are renders from the actual block plans. **The redesign is not in the current 3.0.8 build.**

### Compact market · 70 × 70

![Aerial render of the compact Christmas market, with the tree, stalls, igloos and rink](docs/presets/christmas-market-70-aerial.png)

[Market at street level](docs/presets/christmas-market-70-street.png) · [Rink at night](docs/presets/christmas-market-70-night.png)

### Alpine showcase · 100 × 100

The larger layout adds two alpine lodges, a woodcutters’ yard, sleigh staging, and a larger rink.

![Aerial render of the alpine showcase, with two lodges and wider snowy paths around the market and rink](docs/presets/christmas-village-showcase.png)

[Market at street level](docs/presets/christmas-market-100-street.png) · [Rink at night](docs/presets/christmas-market-100-night.png)

## Preset gallery

These renders show actual block layouts exported from AI Build 3.0.8. They are not AI concept images or in-game screenshots. Each command works offline on a clear, flat site.

### Christmas village

![Christmas village with a decorated spruce, striped market stalls, six igloos and an ice rink on a snowy square](docs/presets/christmas-village.png)

`/aibuild Christmas village 70x70x48`

### Alpine fort

![Stone fort with four crenellated towers, a timber entrance and an open courtyard](docs/presets/alpine-fort.png)

`/aibuild build a small alpine fort 21x19x12`

### Desert cottage

![Sandstone cottage with an acacia roof, chimney and two shrubs framing the entrance](docs/presets/desert-cottage.png)

`/aibuild desert cottage 13x11x10 with a garden`

### Medieval watchtower

![Timber watchtower on a cobblestone base with braced posts and a covered lookout](docs/presets/medieval-watchtower.png)

`/aibuild medieval watchtower 11x11x15`

### Tuscan house

![Tuscan house with pale walls, dark timber, a terracotta-colored brick roof and shrubs by the entrance](docs/presets/tuscan-house.png)

`/aibuild Tuscan house 17x15x12 with a garden`

<a id="install--configure"></a>

## Admin and contributor docs

- [Install, permissions and configuration](docs/server-setup.md)
- [Commands, limits and troubleshooting](docs/commands.md)
- [Runtime verification and test scope](docs/verification.md)
