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
