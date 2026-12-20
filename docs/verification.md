# AI Build verification evidence

For current behavior see the [command reference](commands.md) and [server setup](server-setup.md). The results below are fixture checks, not guarantees for every Paper release, a live OpenAI account, or production load.

## 3.0.8 Christmas village

The 70 × 70 × 48 default was tested with a protocol client on disposable loopback **Paper 26.1.2 build 7 with Java 25**. The release passed **88 offline JUnit tests**.

- The winter preset produced 9,595 planned blocks and an 18,483-cell targeted replacement preview. The fixture verified all 16 stalls, six igloos, the rink and tree.
- A test chest blocked replacement. A preview wrote nothing, confirmation rejected a player in the volume, and the build kept an overhead marker outside the targeted clearance.
- Construction made 9,597 actual changes, including two safety-clearance cells. Undo restored all 9,597 with no skips.
- The optional AI path was not tested with a live OpenAI key. Mock-provider tests covered request/response handling and invalid results. The [visual redesign preview](../README.md#christmas-village-redesign-preview) is labeled separately from this release.

## Historical Architect 3.0 acceptance run

Tested with no provider key, synthetic operator, empty loopback-only flat world on Paper **26.1.2-7-main@6f4b004**, Java 25, 768 MiB JVM heap. No production world, player data or credentials were used. The JAR built with Gradle 8.10.2 and Java 17 targets Paper API 1.20.1. The older API target was not separately server-tested.

- 65 JUnit tests passed, 0 failed/skipped. 7 new test cases exercise 36 family/palette/min–max/garden combinations plus brief parsing, model-output restrictions and structural features.
- The real player issued the slash commands. An invalid size and unknown unconfigured family were rejected. A diamond-block obstacle aborted preflight with no writes; an in-world check independently confirmed it remained diamond.
- Alpine fort, 21×19×12: **1,443 placed**, command-to-completion 9.163 s. Client received 137 build-bar updates across 12 layers, 274 block-change packets; packet grouping means this is not the number of individual blocks. A server-side world query verified the open gate and a chiseled tower cap.
- The player replaced an actual fort block with gold; undo restored **1,442** matching blocks, left one later edit alone, and a world query verified both gold and the cleared tower.
- A partly built cottage was cancelled after 11 blocks; undo restored all 11. A fresh rotated desert cottage finished with **448** blocks; independent world queries checked the workshop and a correctly rotated south-facing acacia roof stair.
- For the fort, 180/182 completed non-final scheduler slices measured ≤3 ms, one was 3–10 ms, one **52.512 ms**. P95 ≤3 ms, not zero-lag; cold startup, Paper callbacks and JVM/OS pauses cannot be preempted. Cottage: 51 measured slices, max 1.876 ms. These are elapsed plugin slice timings, not whole-server MSPT or a production load test. Old plugin was inspected, not benchmarked head-to-head.
- The live-model path was not sent to OpenAI. Tests exercised structured output parsing and explicit dimension/palette constraints offline. The local catalog has three families; unsupported concepts are reported honestly.
- Fixture driver: `tools/paper-smoke.cjs`. Code path / output is also reproducible offline with `tools/DumpDesign.java`.

## Alpine Christmas villages (3.0.9)

The 70 × 70 × 48 compact build remains the default; the 100 × 100 × 48 showcase is an explicit size. Each has sixteen individually stocked stalls, six furnished igloos, a full rink with two concessions, and the decorated tree. The larger layout adds lodges, workyards and a rink-side terrace. Layouts smaller than 70 × 70 use the earlier generator.

| Runtime fixture | Planned design blocks | Targeted replacement cells | Actual writes and restored blocks |
| --- | ---: | ---: | ---: |
| 70 × 70 × 48, default orientation | 12,718 | 19,890 | 12,720 |
| 100 × 100 × 48, east-facing | 21,125 | 36,944 | 21,127 |

- All 88 offline JUnit tests passed. Regression coverage includes plot bounds, ground-connected details, lantern support, navigable routes, sixteen distinct merchandise pairs, six accessible igloos, and skating clearance.
- On a disposable **Paper 26.1.2 build 7 / Java 25** server, Paper parsed and round-tripped 195 distinct block states across the four tested sizes and all four cardinal rotations. A Minecraft protocol client ran both target builds via the normal replacement commands. The fixture checked container protection, no changes before confirmation, occupied-volume rejection, exact placed block data, and complete undo. Fixture-only scheduler limits were raised to shorten the functional test, not to measure production performance.
- Two review passes used aerial, street-level and simulated-night renders of the actual compiled blueprints with vanilla textures. The night preview lighting is illustrative. Layered snow near bright emitters uses permanent pale trim to avoid melting; ordinary snow remains elsewhere. The preset does not set the time, add entities, or write container inventories.

## 3.0.10 pre-build preview

- **92 offline JUnit tests passed.** The preview tests check exact world bounds for even-sized, rectangular designs facing each cardinal direction, change classification, nearby corner visibility, fixed particle bounds, and reproducible frames.
- Two real Minecraft protocol clients connected to a disposable **Paper 26.1.2 build 7 / Java 25** server. An ordinary fort builder without replacement permission received the outline; a nearby observer received no preview particles. The test confirmed no blocks before approval or after cancellation, refused stale buttons and a player inside the volume, and kept the original orientation after the builder turned. It placed and then restored all 1,443 blocks.
- The east-facing 100×100 alpine village preview reported **21,124 additions, one replacement and two clearances** after checking 36,944 target positions. A chest stopped the check. The approved build matched 21,125 designed block states, left a marker above the cleared walking space untouched, and restored all 21,127 changes on undo.
- A real 60-second wait expired the preview; confirmation was then refused and an independent block query verified the area was still unchanged. The tests inspected protocol packets and world state, not visual fidelity on a rendered Java or Bedrock client. The paid provider was not used.

## 3.0.11 full-box replacement

- **93 offline tests passed.** Full replacement supports a 500,000-cell volume; it surveys at most 2,048 cells per tick within the scheduler's time budget, and retains only changed cells for placement. Empty gaps are checked without allocating historical block snapshots. One replacement may snapshot at most 1,024 existing block entities; use a smaller area if over that limit.
- On a disposable Paper 26.1.2 build 7 / Java 25 server, a real player ran the 100×100×48 Christmas village in replace mode. The 480,000-cell read-only survey finished before the 60-second confirmation window opened. The exact preview counts were 21,121 new blocks, 4 replacements, and 4 clearances. Confirmation was refused inside the volume. Normal mode still refused water and a simulated `BlockBreakEvent` veto prevented even confirmed replacement.
- The build matched all 21,125 designed block states. It cleared both walking-height and high unplanned blocks, including waterlogged terrain, and left markers just outside the box unchanged. Undo restored all 21,129 writes, including bedrock, water source and flowing levels, lava, and a waterlogged chest.
- A chest contained 4 diamonds during the preview and was edited to hold 7 before approval. After undo, Paper reported the exact 7-item inventory, verifying the snapshot was taken at the write rather than at preview time. Both build and undo emitted no dropped-item entities in that fixture. This does not guarantee restoration of fluid flow or changes outside the recorded blocks or interoperability with every protection plugin.

## 3.0.12 live replacement within the confirmed box

- **93 offline tests passed.** The full-box preview still checks the site without writes. After confirmation the job revisits the whole immutable volume, including previously empty and matching cells. The read/skip loop has a separate limit and shares the scheduler's time budget; actual writes remain limited per tick.
- On disposable Paper 26.1.2 build 7 / Java 25, a real client previewed the 100×100×48 village (480,000 cells), then inserted solid blocks into positions that were previously matching or empty. A further solid was inserted after construction began. The confirmed job completed **21,131 writes** and matched all **21,125** design states; an originally dry block that became waterlogged before placement was processed normally.
- Undo restored **21,130** changes and left one edit made after construction alone. A chest contained seven diamonds at removal, and a second chest added after preview contained three emeralds; both were restored exactly. No dropped item entities appeared in the two tested chest areas during build or undo. This does not imply a rollback of neighboring fluid simulation.
- Ordinary mode still refused water. Separate `BlockBreakEvent` and `BlockPlaceEvent` vetoes were honored. A break callback that mutated a block or its stored inventory was not overwritten.

## 3.0.14 Stonegate compact layout and coast placement

- Paper 26.1.2 build 7 and GriefPrevention 16.18.4, with its sky-tree check enabled, reproduced the original stopped build: the first decorative azalea was denied immediately after 3,404 successful placements on an elevated waterfront site. The old undo restored all 3,404. Azaleas are vanilla sapling-tagged blocks; the preset now uses static persistent foliage for ornamental shrubs instead. Claim and build permissions remain enforced.
- The large layout completed on the same protected shoreline: 11,142 exact planned block states, 1,452 support checks, and 11,142 undo restores with no skips. The compact layout passed 6,597 exact planned states, 740 support checks, and full-box clearing. Its copper-roofed infirmary, refectory, stair, guard tower and cell gallery remain separately usable.
- A real test client opened and closed all eight compact cell doors and all three front gates, and opened the smoker, brewing stand and barrel interfaces. After interactions every blueprint state still matched. Full replacement undo restored 6,598 changes with no skips, including source and flowing water and a waterlogged chest with its seven items. The outside sentinel block was left intact.

## 3.0.15 Ligurian seaside villa

`SeasideVillaTest` verifies the exact 20×20×14 envelope including the courtyard and roof, deterministic generation, aliases and size rejection, shutter facings, functional bed and door halves, and kitchen and terrace fixtures. A two-block clearance search checks the route from the sea gate to the sitting room, kitchen and stair, and from the upper landing to the bedroom and loggia balcony. Both stair lanes have five consecutive steps with two blocks of headroom. All palette materials have placement items; the courtyard uses moss, static topiary and a glass-tiled reflecting basin instead of grass that can turn to dirt, growable saplings or uncontained water. The standard command is `/aibuild seaside villa`; preview, build and undo use the existing architect pipeline.
