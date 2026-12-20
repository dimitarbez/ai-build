package com.example.aibuild.architect;
import java.util.*;
import java.util.concurrent.*;
import java.lang.reflect.Method;
import org.bukkit.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.structure.StructureRotation;
import org.bukkit.boss.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.*;
import org.bukkit.util.BoundingBox;
import org.bukkit.plugin.java.JavaPlugin;

/** Exactly one shared scheduler: caps both world reads and writes across all builders. */
public final class ArchitectPlugin extends JavaPlugin implements Listener, CommandExecutor {
    private final LinkedHashMap<UUID,Job> jobs=new LinkedHashMap<>();
    private final LinkedHashMap<UUID,Record> history=new LinkedHashMap<>();
    private final Map<UUID,Long> last=new HashMap<>(), lastRequest=new HashMap<>();
    private ExecutorService pool; private BriefPlanner planner; private FreeformPlanner freeform;
    private int cap,perSlice,maxJobs,undoLimit,cooldown; private long budget;
    private int turn;
    private Particle previewDust;
    private BlockData empty;
    private static final int MAX_CHECKS_PER_TICK=2048, MAX_TILE_SNAPSHOTS=1024, MAX_SAVED_CHANGES=1_000_000;
    private static final Object UNCHECKABLE_TILE=new Object();
    private final Map<Class<?>,Optional<Method>> tileMethods=new HashMap<>();
    private static final Map<SitePreview.Effect,Particle.DustOptions> PREVIEW_COLORS=Map.of(
        SitePreview.Effect.OUTLINE,new Particle.DustOptions(Color.fromRGB(70,185,255),1.3f),
        SitePreview.Effect.PLACE,new Particle.DustOptions(Color.fromRGB(95,250,135),1.05f),
        SitePreview.Effect.REPLACE,new Particle.DustOptions(Color.fromRGB(255,207,76),1.05f),
        SitePreview.Effect.CLEAR,new Particle.DustOptions(Color.fromRGB(255,102,112),1.05f));
    enum Phase {PLANNING,CHECK,CONFIRM,BUILD,UNDO}
    record Change(int x,int y,int z,BlockData before,BlockData after,BlockState beforeTile,Object afterTile){}
    record Record(UUID world,List<Change> changes,int tiles){}
    static final class Job {
        UUID id,world; int ax,ay,az,rotation,index,checked,placed,skipped,ticks,capturedTiles; long worst; final int[] latency=new int[6]; Phase phase=Phase.PLANNING; BossBar bar;
        int width,height,depth; String label; List<Blueprint.Cell> cells; boolean replace,freeform; long confirmBy;
        SitePreview preview; UUID previewId; int previewTicks,frameIndex; List<SitePreview.Dot> previewFrame=List.of(); final Map<String,BlockData> palette=new HashMap<>();
        final List<Change> changes=new ArrayList<>(); Future<?> planning;
        int[] pos(Blueprint.Cell p){
            int x=p.x()-width/2, z=p.z();
            return switch(rotation){case 1->new int[]{ax-z,ay+p.y(),az+x};case 2->new int[]{ax-x,ay+p.y(),az-z};case 3->new int[]{ax+z,ay+p.y(),az-x};default->new int[]{ax+x,ay+p.y(),az+z};};
        }
    }
    @Override public void onEnable(){
        saveDefaultConfig();
        empty=Bukkit.createBlockData(Material.AIR);
        cap=clamp(getConfig().getInt("architect.operations_per_tick",32),1,128);
        perSlice=clamp(getConfig().getInt("architect.per_job_slice",12),1,cap);
        budget=clamp(getConfig().getInt("architect.tick_budget_micros",1500),100,5000)*1000L;
        maxJobs=clamp(getConfig().getInt("architect.max_jobs",2),1,4);
        undoLimit=clamp(getConfig().getInt("architect.undo_histories",8),1,32);
        cooldown=clamp(getConfig().getInt("build.cooldown_seconds",15),0,3600);
        String key=getConfig().getString("openai.api_key","");
        if(key.isBlank()||key.contains("PUT_YOUR")||key.contains("REPLACE")||key.length()<20)key=System.getenv("OPENAI_API_KEY");
        planner=new BriefPlanner(key,getConfig().getString("openai.model","gpt-4o-mini"));
        freeform=new FreeformPlanner(key,getConfig().getString("openai.freeform_model","gpt-4o-mini"));
        pool=Executors.newFixedThreadPool(maxJobs);
        // REDSTONE was renamed DUST in newer Paper. Resolve at runtime for the declared 1.20 API.
        try{previewDust=Particle.valueOf("DUST");}catch(IllegalArgumentException older){previewDust=Particle.valueOf("REDSTONE");}
        var command=Objects.requireNonNull(getCommand("aibuild"));
        command.setExecutor(this);
        command.setTabCompleter((sender,ignored,alias,args)->{
            if(!sender.hasPermission("aibuild.use"))return List.of();
            var choices=BuildHelp.topics(sender.hasPermission("aibuild.ai"),sender.hasPermission("aibuild.replace"));
            if(args.length==2&&args[0].equalsIgnoreCase("help"))
                return choices.stream().filter(t->Set.of("site","presets","preview","ai","replace").contains(t)
                    &&t.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
            if(args.length==2&&(args[0].equalsIgnoreCase("large")||args[0].equalsIgnoreCase("grand")))
                return "prison".startsWith(args[1].toLowerCase(Locale.ROOT))?List.of("prison"):List.of();
            if(args.length==2&&args[0].equalsIgnoreCase("seaside"))
                return "villa".startsWith(args[1].toLowerCase(Locale.ROOT))?List.of("villa"):List.of();
            if(args.length!=1)return List.of();
            var first=new ArrayList<>(choices);
            first.removeAll(List.of("site","presets"));
            first.addAll(List.of("Christmas","Tuscan","seaside","kafana","fort","prison","municipality","watchtower","imagine"));
            return first.stream().filter(t->t.toLowerCase(Locale.ROOT).startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        });
        getServer().getPluginManager().registerEvents(this,this);
        getServer().getScheduler().runTaskTimer(this,this::tick,1,1);
    }
    private int clamp(int i,int min,int max){return Math.max(min,Math.min(i,max));}
    @Override public void onDisable(){if(pool!=null)pool.shutdownNow();for(Job j:jobs.values())if(j.bar!=null)j.bar.removeAll();jobs.clear();history.clear();}
    @EventHandler public void quit(PlayerQuitEvent e){Job j=jobs.get(e.getPlayer().getUniqueId());if(j!=null)stop(j,"Stopped on disconnect.",true);}
    @EventHandler public void worldChanged(PlayerChangedWorldEvent e){
        Job j=jobs.get(e.getPlayer().getUniqueId());
        if(j!=null)stop(j,"Stopped: you left the build world.",true);
    }
    @Override public boolean onCommand(CommandSender s,Command cmd,String label,String[] args){
        if(!(s instanceof Player p)){s.sendMessage("Stand on-site and run this command as a player.");return true;}
        if(!p.hasPermission("aibuild.use")){p.sendMessage("No permission to build.");return true;}
        String prompt=String.join(" ",args).trim(); UUID id=p.getUniqueId(); Job running=jobs.get(id);
        if(prompt.equalsIgnoreCase("status")){p.sendMessage(running==null?"No active build.":running.bar.getTitle());return true;}
        String action=prompt.toLowerCase(Locale.ROOT);
        if(action.equals("preview")){
            if(running==null)p.sendMessage("No preview. Run a build brief first. /aibuild help presets");
            else if(running.phase==Phase.CONFIRM&&System.nanoTime()<running.confirmBy)showPreview(p,running);
            else if(running.phase==Phase.PLANNING||running.phase==Phase.CHECK)p.sendMessage("Preparing the preview. No blocks have changed.");
            else p.sendMessage("No preview is waiting for confirmation.");
            return true;
        }
        if(action.equals("cancel")||action.startsWith("cancel ")){
            if(running==null)p.sendMessage("No active build.");
            else if(!matchesPreviewButton(running,prompt.substring(6).trim()))p.sendMessage("That preview button is out of date. Use /aibuild preview.");
            else stop(running,running.changes.isEmpty()?"Cancelled. No blocks changed.":"Cancelled. Use /aibuild undo to reverse placed blocks.",true);
            return true;
        }
        if(action.equals("confirm")||action.startsWith("confirm ")){
            if(running==null||running.phase!=Phase.CONFIRM){p.sendMessage("No build preview to confirm.");return true;}
            if(!matchesPreviewButton(running,prompt.substring(7).trim())){p.sendMessage("That preview button is out of date. Use /aibuild preview.");return true;}
            if(!permitted(p,running)||!p.getWorld().getUID().equals(running.world)||System.nanoTime()>=running.confirmBy){
                stop(running,"Preview is no longer valid. No blocks changed.",false);return true;
            }
            var b=running.preview.bounds();
            var area=new BoundingBox(b.minX(),b.minY(),b.minZ(),b.maxX()+1,b.maxY()+1,b.maxZ()+1);
            if(p.getWorld().getPlayers().stream().anyMatch(pl->pl.getGameMode()!=GameMode.SPECTATOR&&pl.getBoundingBox().overlaps(area))){
                p.sendMessage("Someone is inside the previewed build volume. Step outside before confirming.");return true;
            }
            begin(running);progress(running);
            p.sendMessage("Confirmed. Building in the previewed area from the bottom up.");
            return true;
        }
        if(prompt.isBlank()||prompt.equalsIgnoreCase("help")||prompt.toLowerCase(Locale.ROOT).startsWith("help ")){
            showHelp(p,prompt.length()>4?prompt.substring(5).trim():"help");
            return true;
        }
        if(running!=null||jobs.size()>=maxJobs){p.sendMessage("Builder busy. Use /aibuild status or try again shortly.");return true;}
        if(prompt.equalsIgnoreCase("undo")){
            Record r=history.get(id);if(r==null){p.sendMessage("Nothing to undo.");return true;}
            if(!r.world().equals(p.getWorld().getUID())){p.sendMessage("Return to the build world to undo.");return true;}
            Job j=newJob(p,false);j.changes.addAll(r.changes());j.phase=Phase.UNDO;j.index=j.changes.size()-1;history.remove(id);progress(j);return true;
        }
        if(prompt.length()>400){p.sendMessage("Keep the brief under 400 characters.");return true;}
        long remaining=remainingCooldown(last,id,cooldown);
        if(remaining>0){p.sendMessage("Build cooldown: "+remaining+"s left. /aibuild help is available.");return true;}
        boolean replace=PlacementPolicy.isReplacement(prompt);
        if(replace&&!p.hasPermission("aibuild.replace")){p.sendMessage("No permission to replace terrain.");return true;}
        String request=replace?prompt.substring(7).trim():prompt;
        if(request.isEmpty()){p.sendMessage("Usage: /aibuild replace <brief>");return true;}
        String mode=request.toLowerCase(Locale.ROOT);
        if(mode.equals("ai")||mode.startsWith("ai ")){
            if(!p.hasPermission("aibuild.ai")){p.sendMessage("No permission to use paid AI mode.");return true;}
            FreeformPlanner.Request requested;
            try{requested=FreeformPlanner.Request.parse(request.substring(2).trim());}
            catch(IllegalArgumentException ex){p.sendMessage(ex.getMessage());return true;}
            if(!freeform.configured()){p.sendMessage("AI mode needs an OpenAI API key on the server. Preset builds still work offline. /aibuild help presets");return true;}
            if(!allowRequest(p))return true;
            Job j=newJob(p,replace);
            j.freeform=true;
            String stage="AI is designing your blueprint; no blocks placed";
            j.bar.setTitle(stage);p.sendMessage(stage+". /aibuild cancel to stop.");
            if(replace)p.sendMessage("Step outside the entrance area. The full volume will be checked before confirmation.");
            j.planning=pool.submit(()->{
                try{
                    var dims=requested.dims();
                    var blocks=freeform.plan(requested);
                    var cells=replace?PlacementPolicy.volume(dims.width(),dims.depth(),dims.height(),blocks):blocks;
                    deliver(()->ready(j,dims.width(),dims.depth(),dims.height(),"AI design "+dims.label(),blocks.size(),cells,""));
                }catch(InterruptedException|CancellationException ex){Thread.currentThread().interrupt();}
                catch(Exception ex){
                    String msg=ex instanceof IllegalArgumentException?ex.getMessage():
                        ex instanceof TimeoutException?"AI design timed out. Try a simpler brief. No blocks changed.":
                        "AI design request failed. Check the provider connection and try again. No blocks changed.";
                    deliver(()->{if(jobs.get(id)==j)stop(j,msg,false);});
                }
            });
            return true;
        }
        boolean ai=request.toLowerCase(Locale.ROOT).startsWith("imagine ");
        String brief=ai?request.substring(8).trim():request;
        boolean recognized=Design.family(brief.toLowerCase(Locale.ROOT))!=null;
        if(!recognized&&!planner.configured()){p.sendMessage("No local match. Type /aibuild help presets for commands, or /aibuild help ai to check freeform availability.");return true;}
        boolean remote=(ai||!recognized)&&planner.configured();
        if(remote&&!allowRequest(p))return true;
        Job j=newJob(p,replace);
        String stage=remote?"Interpreting brief (AI); no blocks placed":"Drafting local architecture; no blocks placed";
        j.bar.setTitle(stage);p.sendMessage(stage+". /aibuild cancel to stop.");
        if(replace)p.sendMessage("The entrance starts where you stood. Step outside the previewed area before confirming.");
        j.planning=pool.submit(()->{
            try {
                String note="";Design d;
                if(remote){
                    try{d=planner.plan(brief);}
                    catch(InterruptedException ex){Thread.currentThread().interrupt();return;}
                    catch(Exception ex){if(!recognized)throw new IllegalArgumentException("AI could not map that brief. Try /aibuild help presets to see the available designs.");d=Design.parse(brief,null,null,null);note="AI unavailable; using the recognized local design. ";}
                }else d=Design.parse(brief,null,null,null);
                List<Blueprint.Cell> blueprint=Blueprint.compile(d).cells();
                List<Blueprint.Cell> cells=replace?PlacementPolicy.volume(d,blueprint):blueprint;
                Design chosen=d;String intro=note;
                deliver(()->ready(j,chosen.width(),chosen.depth(),chosen.height(),chosen.label(),blueprint.size(),cells,intro));
            }catch(Exception ex){String msg=ex instanceof IllegalArgumentException?ex.getMessage():"Could not draft this structure.";deliver(()->{if(jobs.get(id)==j)stop(j,msg,false);});}
        });return true;
    }
    private static boolean permitted(Player p,Job j){
        return p.hasPermission("aibuild.use")&&(!j.replace||p.hasPermission("aibuild.replace"))&&(!j.freeform||p.hasPermission("aibuild.ai"));
    }
    private static boolean matchesPreviewButton(Job j,String token){
        // A bare command confirms today's preview; a button can only act on its own preview.
        return token.isEmpty()||j.phase==Phase.CONFIRM&&j.previewId.toString().equals(token);
    }
    private static Component previewButton(String title,NamedTextColor color,String action,UUID id,String description){
        return Component.text("["+title+"]",color)
            .clickEvent(ClickEvent.runCommand("/aibuild "+action+" "+id))
            .hoverEvent(HoverEvent.showText(Component.text(description)));
    }
    private void showPreview(Player p,Job j){
        SitePreview view=j.preview;
        long seconds=Math.max(1,TimeUnit.NANOSECONDS.toSeconds(j.confirmBy-System.nanoTime()+999_999_999L));
        p.sendMessage(Component.text("Preview ready · "+j.label,NamedTextColor.AQUA)
            .append(Component.text("  ("+view.bounds().coordinates()+")",NamedTextColor.GRAY)));
        p.sendMessage(Component.text(j.replace?"Estimate at preview: ":"",NamedTextColor.GRAY)
            .append(Component.text("New "+view.count(SitePreview.Effect.PLACE),NamedTextColor.GREEN))
            .append(Component.text("  ·  Replace "+view.count(SitePreview.Effect.REPLACE),NamedTextColor.GOLD))
            .append(Component.text("  ·  Clear "+view.count(SitePreview.Effect.CLEAR),NamedTextColor.RED))
            .append(Component.text("  ·  No blocks changed yet",NamedTextColor.GRAY)));
        if(previewDust!=null)
            p.sendMessage(Component.text("Blue: outer bounds. Colored dots mark examples, not every affected block.",NamedTextColor.GRAY));
        String scope=j.replace?"Full-box replacement: current blocks inside the blue outline are replaced or cleared, even if they change after the preview."
            :"Only planned blocks are added. Existing blocks are not overwritten.";
        p.sendMessage(Component.text(scope,NamedTextColor.GRAY));
        if(j.replace){
            p.sendMessage(Component.text("Warning: This removes terrain, fluids, and "+view.tileCount()
                +" block entities, including any items inside. Back up anything valuable. Undo is not a world backup.",NamedTextColor.GOLD));
            if(view.changesFluid()){
                p.sendMessage(Component.text("Fluid affected at check: "+view.fluidCount(PlacementPolicy.Fluid.WATER)+" water, "
                    +view.fluidCount(PlacementPolicy.Fluid.LAVA)+" lava, "+view.fluidCount(PlacementPolicy.Fluid.WATERLOGGED)
                    +" waterlogged. Nearby fluids can flow back or spread. Undo does not cover neighboring flow.",NamedTextColor.GOLD));
            }
        }
        p.sendMessage(previewButton("Confirm",NamedTextColor.GREEN,"confirm",j.previewId,"Start building at the previewed location.")
            .append(Component.space()).append(previewButton("Cancel",NamedTextColor.RED,"cancel",j.previewId,"Discard this preview without editing the world."))
            .append(Component.text("   Step outside the box first. "+seconds+"s left. /aibuild confirm",NamedTextColor.GRAY)));
    }
    private void drawPreview(Job j,Player p,long deadline){
        if(previewDust==null||j.preview==null)return;
        try{
            if(j.previewTicks++%SitePreview.FRAME_TICKS==0){
                Location eye=p.getEyeLocation();
                j.previewFrame=j.preview.frame(eye.getX(),eye.getY(),eye.getZ(),j.phase==Phase.CONFIRM);
                j.frameIndex=0;
            }
            for(int i=0;i<SitePreview.POINTS_PER_TICK&&j.frameIndex<j.previewFrame.size()&&System.nanoTime()<deadline;i++){
                var dot=j.previewFrame.get(j.frameIndex++);
                p.spawnParticle(previewDust,dot.x(),dot.y(),dot.z(),1,0,0,0,0,PREVIEW_COLORS.get(dot.effect()));
            }
        }catch(RuntimeException ex){
            // A visual compatibility problem must not invalidate a checked job or allow implicit placement.
            previewDust=null;
            getLogger().log(java.util.logging.Level.WARNING,"Particle preview unavailable; using the coordinate and block-count preview.",ex);
        }
    }
    private void showHelp(Player p,String topic){
        p.sendMessage(Component.text("AI Build · "+(topic.equalsIgnoreCase("help")?"Quick guide":topic),NamedTextColor.GOLD));
        for(var hint:BuildHelp.page(topic,p.hasPermission("aibuild.ai"),p.hasPermission("aibuild.replace"),freeform.configured())){
            p.sendMessage(Component.text(hint.title()+": ",NamedTextColor.WHITE).append(Component.text(hint.detail(),NamedTextColor.GRAY)));
            if(!hint.example().isEmpty())
                p.sendMessage(Component.text("  "+hint.example(),NamedTextColor.AQUA)
                    .clickEvent(ClickEvent.suggestCommand(hint.example()))
                    .hoverEvent(HoverEvent.showText(Component.text("Click to put this in chat. It won't run until you send it."))));
        }
    }
    private long remainingCooldown(Map<UUID,Long> times,UUID id,int seconds){
        return Math.max(0,(times.getOrDefault(id,0L)+seconds*1000L-System.currentTimeMillis()+999)/1000);
    }
    private boolean allowRequest(Player p){
        UUID id=p.getUniqueId();long left=remainingCooldown(lastRequest,id,Math.max(15,cooldown));
        if(left>0){p.sendMessage("AI request cooldown: "+left+"s left. Offline presets are available.");return false;}
        lastRequest.put(id,System.currentTimeMillis());return true;
    }
    private void begin(Job j){j.phase=Phase.BUILD;j.previewFrame=List.of();j.preview=null;last.put(j.id,System.currentTimeMillis());}
    private int[] corner(Job j,boolean far){
        return j.pos(far?new Blueprint.Cell(j.width-1,j.height-1,j.depth-1,"air"):new Blueprint.Cell(0,0,0,"air"));
    }
    private void ready(Job j,int width,int depth,int height,String label,int planned,List<Blueprint.Cell> cells,String intro){
        if(jobs.get(j.id)!=j)return;
        j.width=width;j.depth=depth;j.height=height;j.label=label;j.cells=cells;j.phase=Phase.CHECK;
        j.preview=new SitePreview(SitePreview.Bounds.enclosing(corner(j,false),corner(j,true)),j.replace);
        var online=Bukkit.getPlayer(j.id);
        if(online!=null)online.sendMessage(intro+"Blueprint: "+label+" (width × depth × height); "+planned+" planned blocks"+(j.replace?", "+cells.size()+" site cells":"")+". Checking the site.");
        progress(j);
    }
    private void deliver(Runnable r){if(isEnabled())try{getServer().getScheduler().runTask(this,r);}catch(org.bukkit.plugin.IllegalPluginAccessException ignored){}}
    private Job newJob(Player p,boolean replace){
        Job j=new Job(); Location a=p.getLocation();j.id=p.getUniqueId();j.world=a.getWorld().getUID();j.rotation=Math.floorMod(Math.round(a.getYaw()/90f),4);
        int[] dx={0,-1,0,1},dz={1,0,-1,0};int off=replace?0:clamp(getConfig().getInt("build.forward_offset_blocks",3),2,12);j.replace=replace;
        j.ax=a.getBlockX()+dx[j.rotation]*off;j.ay=a.getBlockY()-(replace?1:0);j.az=a.getBlockZ()+dz[j.rotation]*off;
        j.bar=Bukkit.createBossBar("Preparing…",BarColor.YELLOW,BarStyle.SOLID);j.bar.setProgress(0);j.bar.addPlayer(p);jobs.put(j.id,j);return j;
    }
    private void tick(){
        if(jobs.isEmpty())return;
        List<Job> active=new ArrayList<>(jobs.values());int n=active.size(),start=Math.floorMod(turn++,n);
        long end=System.nanoTime()+budget;int ops=0;
        // One bounded slice per job per tick: light loads need not exhaust the global allowance.
        for(int k=0;k<n&&ops<cap&&System.nanoTime()<end;k++){
            Job j=active.get((start+k)%n);Player p=Bukkit.getPlayer(j.id);World w=Bukkit.getWorld(j.world);
            if(jobs.get(j.id)!=j)continue;
            if(p==null||w==null||p.getWorld()!=w||!permitted(p,j)){stop(j,"Stopped: player, permission or world changed.",true);continue;}
            if(j.phase==Phase.PLANNING)continue;
            if(j.phase==Phase.CONFIRM){
                if(System.nanoTime()>=j.confirmBy)stop(j,"Preview expired. No blocks changed.",false);
                else drawPreview(j,p,end);
                continue;
            }
            if(j.phase==Phase.CHECK)drawPreview(j,p,end);
            long started=System.nanoTime();j.ticks++;
            try{
                if(j.phase==Phase.CHECK){
                    // Dense surveys are read-only. Keep their own count limit and share the ordinary wall-clock budget.
                    int limit=j.replace?MAX_CHECKS_PER_TICK:cap;
                    long surveyEnd=Math.min(end,System.nanoTime()+budget/n);
                    for(int i=0;i<limit&&System.nanoTime()<surveyEnd&&jobs.get(j.id)==j&&j.phase==Phase.CHECK;i++)
                        step(j,p,w);
                }else if(j.phase==Phase.BUILD&&j.replace){
                    // Re-read the whole box; skips consume time and read budget but not the write allowance.
                    int writesBefore=j.placed, allowance=Math.min(perSlice,cap-ops);
                    long sliceEnd=Math.min(end,System.nanoTime()+budget/n);
                    for(int i=0;i<MAX_CHECKS_PER_TICK&&j.placed-writesBefore<allowance
                        &&System.nanoTime()<sliceEnd&&jobs.get(j.id)==j;i++)step(j,p,w);
                    ops+=j.placed-writesBefore;
                }else{
                    int writesBefore=j.placed;
                    for(int i=0;i<perSlice&&j.placed-writesBefore<perSlice&&ops<cap&&System.nanoTime()<end
                        &&jobs.get(j.id)==j;i++,ops++)step(j,p,w);
                }
                if(jobs.get(j.id)==j)progress(j);
            }catch(RuntimeException ex){getLogger().log(java.util.logging.Level.WARNING,"Architect job stopped at index "+j.index,ex);stop(j,"Build stopped safely. Use /aibuild undo for placed blocks.",true);}
            long nanos=System.nanoTime()-started;j.worst=Math.max(j.worst,nanos);j.latency[nanos<=500000?0:nanos<=1500000?1:nanos<=3000000?2:nanos<=10000000?3:nanos<=50000000?4:5]++;
        }
    }
    private boolean inSite(World w,int x,int y,int z){return y>=w.getMinHeight()&&y<w.getMaxHeight()&&w.isChunkLoaded(x>>4,z>>4)&&w.getWorldBorder().isInside(new Location(w,x+.5,y,z+.5));}
    private boolean overlapsPlayer(Block b){
        BoundingBox box=new BoundingBox(b.getX(),b.getY(),b.getZ(),b.getX()+1,b.getY()+1,b.getZ()+1);
        return b.getWorld().getPlayers().stream().anyMatch(player->player.getGameMode()!=GameMode.SPECTATOR && player.getBoundingBox().overlaps(box));
    }
    private void step(Job j,Player p,World w){
        if(j.phase==Phase.CONFIRM)return;
        if(j.phase==Phase.UNDO){
            if(j.index<0){stop(j,"Undo finished; "+j.placed+" restored, "+j.skipped+" changed or protected blocks left untouched.",false);return;}
            Change c=j.changes.get(j.index);
            if(!inSite(w,c.x,c.y,c.z)){stop(j,"Undo paused: return to the loaded build site and run undo again.",true);return;}
            Block b=w.getBlockAt(c.x,c.y,c.z);
            if(stillMatches(b,c)){
                if((c.before.getMaterial().isSolid()||PlacementPolicy.fluid(c.before)!=null)&&overlapsPlayer(b)){stop(j,"Undo paused: step outside the affected blocks and run /aibuild undo again.",true);return;}
                var event=new org.bukkit.event.block.BlockBreakEvent(b,p);Bukkit.getPluginManager().callEvent(event);
                if(!event.isCancelled()&&stillMatches(b,c)){
                    restore(b,c.before,c.beforeTile);j.placed++;
                }else j.skipped++;
            }else j.skipped++;
            j.index--;return;
        }
        boolean checking=j.phase==Phase.CHECK;
        int idx=checking?j.checked:j.index;
        if(idx<0||idx>=j.cells.size()){
            if(checking){
                j.phase=Phase.CONFIRM;
                j.previewId=UUID.randomUUID();
                j.confirmBy=System.nanoTime()+TimeUnit.SECONDS.toNanos(SitePreview.LIFETIME_SECONDS);
                j.previewTicks=0;
                progress(j);showPreview(p,j);
            }else stop(j,"Built "+j.label+": "+j.placed+" blocks changed. /aibuild undo",true);
            return;
        }
        var cell=j.cells.get(idx);int[] q=j.pos(cell);int x=q[0],y=q[1],z=q[2];
        if(!inSite(w,x,y,z)){stop(j,"Stopped: site crosses an unloaded chunk, world height or border. Move closer or use a smaller site. /aibuild help site",true);return;}
        Block b=w.getBlockAt(x,y,z);
        // Most cells in a large build are already empty. No state/snapshot/event allocations for this case.
        if(cell.data().equals("air")&&b.getType().isAir()){
            if(checking)j.checked++;else j.index=idx+1;
            return;
        }
        BlockData old=b.getBlockData();
        if(!PlacementPolicy.canPlace(old.getMaterial(),j.replace)){
            stop(j,"Site occupied at "+x+" "+y+" "+z
                +(checking?". No blocks changed.":". /aibuild undo restores any partial build."),true);return;
        }
        var data=cell.data().equals("air")?empty:j.palette.computeIfAbsent(cell.data(),s->{
            BlockData v=Bukkit.createBlockData("minecraft:"+s);v.rotate(StructureRotation.values()[j.rotation]);return v;
        });
        boolean tile=j.replace&&!old.getMaterial().isAir()&&b.getState(false) instanceof TileState;
        if(checking){
            var effect=SitePreview.difference(old.getMaterial().isAir(),data.getMaterial().isAir(),old.equals(data)&&!tile);
            if(j.replace&&effect!=null){
                if(tile){
                    if(j.preview.tileCount()>=MAX_TILE_SNAPSHOTS){
                        stop(j,"Replacement stopped: more than "+MAX_TILE_SNAPSHOTS+" block entities need undo snapshots. Use a smaller area. No blocks changed.",false);return;
                    }
                    j.preview.recordTile();
                }
                j.preview.recordFluid(PlacementPolicy.fluid(old));
            }
            j.preview.record(effect,x,y,z);j.checked++;return;
        }
        if(j.replace&&(!tile&&old.equals(data)||old.getMaterial().isAir()&&data.getMaterial().isAir())){
            j.index=idx+1;return;
        }
        if((data.getMaterial().isSolid()||j.replace&&!old.getMaterial().isAir())&&overlapsPlayer(b)){
            stop(j,"A player is inside the build footprint. Step aside and use /aibuild undo before retrying.",true);return;
        }
        if(tile&&j.capturedTiles>=MAX_TILE_SNAPSHOTS){stopTileLimit(j);return;}
        Object beforeHook=tile?fingerprint(b.getState()):null;
        if(!old.getMaterial().isAir()){
            if(beforeHook==UNCHECKABLE_TILE){
                stop(j,"Cannot safely verify this block entity on this Paper version. /aibuild undo reverses recorded changes.",true);return;
            }
            var event=new org.bukkit.event.block.BlockBreakEvent(b,p);
            Bukkit.getPluginManager().callEvent(event);
            if(event.isCancelled()){
                stop(j,"Terrain replacement refused by protection at "+x+" "+y+" "+z+". /aibuild undo reverses recorded changes.",true);return;
            }
            if(!matchesCurrent(b,old,beforeHook)){
                stop(j,"A protection callback changed the block at "+x+" "+y+" "+z+". Its edit was left in place. /aibuild undo reverses recorded changes.",true);return;
            }
        }
        // Store the live state after the protection hook, not a state captured during preview.
        BlockState previous=b.getState();
        BlockState beforeTile=previous instanceof TileState?previous:null;
        if(data.getMaterial().isAir()){
            b.setBlockData(data,false);
            remember(j,x,y,z,previous.getBlockData(),data,beforeTile,null);j.index=idx+1;return;
        }
        // Bukkit's placement contract exposes the candidate state and its original snapshot.
        Material item=data.getMaterial()==Material.WALL_TORCH?Material.TORCH:data.getMaterial();
        if(!item.isItem())throw new IllegalArgumentException("No placement item for "+data.getMaterial());
        if(beforeTile!=null&&old.getMaterial()==data.getMaterial())b.setBlockData(empty,false);
        b.setBlockData(data,false);
        BlockData written=b.getBlockData();
        if(!written.equals(data)){
            // No place listener has run. Restore an immediate normalization of our own material,
            // or an empty cell we deliberately staged, without replacing an unrelated state.
            if(written.getMaterial()==data.getMaterial()||(beforeTile!=null&&
                old.getMaterial()==data.getMaterial()&&written.getMaterial().isAir()))
                restore(b,previous.getBlockData(),beforeTile);
            placeDiagnostic(b,j,"world-write-mismatch",old,data,written,written,false,true);
            stop(j,"Paper did not keep the requested placement at "+x+" "+y+" "+z
                +". Check the server log. /aibuild undo reverses recorded changes.",true);return;
        }
        Object proposed=tileFingerprint(b);
        if(j.replace&&proposed!=null&&j.capturedTiles>=MAX_TILE_SNAPSHOTS){
            restore(b,previous.getBlockData(),beforeTile);stopTileLimit(j);return;
        }
        var event=new BlockPlaceEvent(b,previous,b.getRelative(BlockFace.DOWN),new ItemStack(item),p,true,EquipmentSlot.HAND);
        var verdict=PlacementPolicy.PlacementVerdict.CANCELLED;
        BlockData after=written;
        try{
            Bukkit.getPluginManager().callEvent(event);
            after=b.getBlockData();
            verdict=PlacementPolicy.PlacementVerdict.from(event.isCancelled(),event.canBuild(),after.equals(data));
        }finally{
            if(verdict!=PlacementPolicy.PlacementVerdict.ACCEPT&&matchesCurrent(b,data,proposed))
                restore(b,previous.getBlockData(),beforeTile);
        }
        if(verdict!=PlacementPolicy.PlacementVerdict.ACCEPT){
            placeDiagnostic(b,j,verdict.name().toLowerCase(Locale.ROOT),old,data,written,after,event.isCancelled(),event.canBuild());
            String why=switch(verdict){
                case CANCELLED->"A server plugin vetoed placement at ";
                case BUILD_DENIED->"A server plugin denied build permission at ";
                case BLOCK_CHANGED->"A placement callback changed the block at ";
                case ACCEPT->throw new IllegalStateException("No placement failure");
            };
            stop(j,why+x+" "+y+" "+z+". /aibuild undo reverses recorded changes.",true);return;
        }
        remember(j,x,y,z,previous.getBlockData(),data,beforeTile,proposed==null?null:tileFingerprint(b));
        j.index=idx+1;
    }
    private void placeDiagnostic(Block block,Job job,String reason,BlockData before,BlockData expected,
                                 BlockData written,BlockData after,boolean cancelled,boolean canBuild){
        getLogger().warning("Placement "+reason+" world="+block.getWorld().getName()+" pos="
            +block.getX()+","+block.getY()+","+block.getZ()+" replace="+job.replace
            +" old="+before.getAsString()+" requested="+expected.getAsString()+" written="+written.getAsString()
            +" after="+after.getAsString()+" cancelled="+cancelled+" canBuild="+canBuild);
    }

    private void stopTileLimit(Job j){
        stop(j,"Block entity undo limit reached ("+MAX_TILE_SNAPSHOTS+"). Use /aibuild undo or retry a smaller plot.",true);
    }
    private void remember(Job j,int x,int y,int z,BlockData before,BlockData after,BlockState tile,Object expectedTile){
        j.changes.add(new Change(x,y,z,before,after,tile,expectedTile));
        if(tile!=null||expectedTile!=null)j.capturedTiles++;
        j.placed++;
    }
    private static void restore(Block block,BlockData data,BlockState tile){
        if(tile==null)block.setBlockData(data,false);
        else if(!tile.update(true,false))throw new IllegalStateException("Block entity snapshot could not be restored");
    }
    private boolean stillMatches(Block block,Change c){return matchesCurrent(block,c.after,c.afterTile);}
    private boolean matchesCurrent(Block block,BlockData expected,Object tile){
        return block.getBlockData().equals(expected)&&(tile==null||
            tile!=UNCHECKABLE_TILE&&tile.equals(fingerprint(block.getState())));
    }
    private Object tileFingerprint(Block block){
        return block.getState(false) instanceof TileState?fingerprint(block.getState()):null;
    }
    private Object fingerprint(BlockState snapshot){
        if(!(snapshot instanceof TileState))return UNCHECKABLE_TILE;
        try{
            var method=tileMethods.computeIfAbsent(snapshot.getClass(),type->{
                try{return Optional.of(type.getMethod("getSnapshotNBT"));}
                catch(NoSuchMethodException ignored){return Optional.empty();}
            });
            // A missing/version-specific API favors leaving an unverifiable container untouched on undo.
            return method.isEmpty()?UNCHECKABLE_TILE:Objects.requireNonNullElse(method.get().invoke(snapshot),UNCHECKABLE_TILE);
        }catch(ReflectiveOperationException|RuntimeException ignored){return UNCHECKABLE_TILE;}
    }
    private void progress(Job j){
        if(j.phase==Phase.PLANNING)return;
        if(j.phase==Phase.CONFIRM){j.bar.setColor(BarColor.BLUE);j.bar.setTitle("Preview · /aibuild confirm or cancel");j.bar.setProgress(1);return;}
        int total=j.phase==Phase.UNDO?j.changes.size():j.cells.size();int done;
        String title;
        if(j.phase==Phase.UNDO){done=total-1-j.index;title="Undo: "+done+"/"+total;}
        else if(j.phase==Phase.CHECK){done=j.checked;title="Checking site: "+done+"/"+total+" · 0 placed";}
        else {done=j.index;int layer=j.cells.get(Math.max(0,Math.min(j.index-1,total-1))).y()+1;title="Building layer "+layer+"/"+j.height+" · "+done+"/"+total+" checked or applied";}
        j.bar.setColor(j.phase==Phase.CHECK?BarColor.YELLOW:BarColor.GREEN);j.bar.setTitle(title);j.bar.setProgress(Math.min(1,Math.max(0,done/(double)Math.max(1,total))));
    }
    private void stop(Job j,String msg,boolean retain){
        jobs.remove(j.id);if(j.planning!=null&&!j.planning.isDone())j.planning.cancel(true);j.bar.removeAll();
        if(retain&&!j.changes.isEmpty()){
            List<Change> changes=j.phase==Phase.UNDO?j.changes.subList(0,j.index+1):j.changes;
            if(!changes.isEmpty()){
                history.remove(j.id);
                int tileCount=(int)changes.stream().filter(c->c.beforeTile!=null||c.afterTile!=null).count();
                history.put(j.id,new Record(j.world,List.copyOf(changes),tileCount));
                while(history.size()>1&&(history.size()>undoLimit
                    ||history.values().stream().mapToInt(r->r.changes.size()).sum()>MAX_SAVED_CHANGES
                    ||history.values().stream().mapToInt(Record::tiles).sum()>MAX_TILE_SNAPSHOTS*2))
                    history.remove(history.keySet().iterator().next());
            }
        }
        var p=Bukkit.getPlayer(j.id);if(p!=null)p.sendMessage(msg);
        getLogger().info("Architect "+j.phase+" placed="+j.placed+" changed="+j.skipped+" ticks="+j.ticks+" priorSlices[<=0.5,1.5,3,10,50,>50ms]="+Arrays.toString(j.latency)+" priorMaxSliceUs="+(j.worst/1000)+" · "+msg);
    }
}
