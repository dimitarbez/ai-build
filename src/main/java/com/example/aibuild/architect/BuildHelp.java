package com.example.aibuild.architect;

import java.util.*;

/** Shared, permission-aware guide and tab suggestions. */
final class BuildHelp {
    record Hint(String title,String detail,String example){}
    static List<String> topics(boolean ai,boolean replace){
        var out=new ArrayList<>(List.of("help","site","presets","preview","confirm","status","cancel","undo"));
        if(ai)out.add("ai");
        if(replace)out.add("replace");
        return List.copyOf(out);
    }
    static List<Hint> page(String topic,boolean ai,boolean replace,boolean key){
        return switch(topic.toLowerCase(Locale.ROOT)){
            case "presets"->List.of(
                new Hint("Christmas village (compact)","70 × 70: sixteen market stalls, six furnished igloos, a decorated central tree and an ice rink. This is the default.","/aibuild Christmas village 70x70x48"),
                new Hint("Christmas village (showcase)","100 × 100: wider winter grounds and more room between attractions. Both sizes need a flat site with loaded chunks.","/aibuild Christmas village 100x100x48"),
                new Hint("Ligurian seaside villa","20 × 20 including gardens: a cozy coastal home with furnished rooms, a working kitchen, sea-facing balcony and vine-covered dining pergola.","/aibuild seaside villa"),
                new Hint("Tuscan house","Brick roof, kitchen, seating and sleeping nook. Add “with a garden” for planting.","/aibuild Tuscan house 17x15x12 with a garden"),
                new Hint("Alpine fort","Four towers, gate, walkway and courtyard market.","/aibuild alpine fort 21x19x12"),
                new Hint("Palazzo Civico","33 × 31 × 25 white quartz town hall: public desks, records office, council chamber and a bell tower.","/aibuild municipality"),
                new Hint("Stonegate Prison (compact)","35 × 43 × 19: eight furnished cells with working locks, climbable watchtowers, kitchen, infirmary and exercise yard.","/aibuild prison"),
                new Hint("Stonegate Prison (large)","51 × 63 × 24: sixteen furnished cells and larger grounds.","/aibuild large prison"),
                new Hint("Bitola kafana","28 × 24 × 12: Macedonian courtyard tavern with a timber porch, grape arbour, kilims, working kitchen, barrel bar and musicians’ nook.","/aibuild kafana"),
                new Hint("Watchtower","Compact lookout with ladder access and a raised deck.","/aibuild watchtower 11x11x15"));
            case "site"->List.of(
                new Hint("Pick a site","Choose flat, clear ground. The front starts three blocks ahead by default. Look in the direction you want the build to extend. The entrance faces back toward you.",""),
                new Hint("Measure it","Sizes are width × depth × height, e.g. 21x19x12. If a chunk is unloaded, walk the footprint before retrying or choose a smaller size.",""),
                new Hint("Keep your blocks","Normal mode never overwrites existing blocks. Build on a fresh site if you already tested this preset.",""));
            case "preview"->List.of(
                new Hint("Inspect the plot","Blue particles mark the outer bounds. Green, gold and red dots mark examples of new, replaced and cleared blocks. The chat shows exact counts from the site check.","/aibuild preview"),
                new Hint("Start or discard","Every build waits for confirmation. Step outside the blue box, then choose Confirm or Cancel within 60 seconds. Your movement does not shift the plot.","/aibuild confirm"));
            case "ai"->!ai?denied():List.of(
                new Hint("Freeform AI",key?"Ask for an original design. Include the style, a clear entrance, interior details, and size. Width/depth 5–41, height 4–32.":"AI is not configured on this server. An admin must set an OpenAI API key; presets work without one.","/aibuild ai seaside lighthouse with furnished keeper's room 19x19x24"),
                new Hint("Imagine vs AI","Imagine interprets a brief as a preset. AI creates new geometry and never silently switches to a preset.",""));
            case "replace"->!replace?denied():List.of(
                new Hint("Replace within a volume","The front is where you stand. Your foundation is one block below your feet. Every preflighted block in the box can change, including terrain, water, lava, bedrock, and containers with stored items.","/aibuild replace Tuscan house 17x15x12"),
                new Hint("Review first","Counts are estimates. Confirm replaces current blocks throughout the box, even if changed after preview. Nearby fluids can flow outside what undo can restore.","/aibuild confirm"),
                new Hint("Volume cap","Replace checks at most 500,000 cells, including empty space between village buildings. Use a backup for anything valuable.",""));
            case "help",""->{
                var out=new ArrayList<>(List.of(
                    new Hint("Presets","See the village, house, seaside villa, fort, town hall, prison and tower, with commands you can edit before running.","/aibuild help presets"),
                    new Hint("Site and orientation","Find out where to stand and how to size the build.","/aibuild help site"),
                    new Hint("Preview first","Check the highlighted area and counts before starting any build.","/aibuild help preview"),
                    new Hint("Progress and undo","Use /aibuild status to check progress, /aibuild cancel to stop, and /aibuild undo to reverse your latest build. Undo is cleared on restart.","/aibuild status")));
                if(ai)out.add(new Hint("Freeform AI",key?"Create new geometry from a prompt.":"Requires a server API key; presets still work.","/aibuild help ai"));
                if(replace)out.add(new Hint("Replace blocks","Preview replacing existing blocks and clearing interior space.","/aibuild help replace"));
                yield List.copyOf(out);
            }
            default->List.of(new Hint("No help topic by that name","Open the guide for available topics.","/aibuild help"));
        };
    }
    private static List<Hint> denied(){return List.of(new Hint("Not available","You don't have permission for this mode.","/aibuild help"));}
    private BuildHelp(){}
}
