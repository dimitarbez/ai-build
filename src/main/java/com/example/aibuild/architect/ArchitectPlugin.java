package com.example.aibuild.architect;
import java.util.*;
import java.util.concurrent.*;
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
    enum Phase {PLANNING,CHECK,CONFIRM,BUILD,UNDO}
    record Change(int x,int y,int z,BlockData before,BlockData after){}
    record Record(UUID world,List<Change> changes){}
    static final class Job {
        UUID id,world; int ax,ay,az,rotation,index,checked,placed,skipped,ticks; long worst; final int[] latency=new int[6]; Phase phase=Phase.PLANNING; BossBar bar;
        int width,height,depth; String label; List<Blueprint.Cell> cells; boolean replace,freeform,winterFootprint; int overwritten,cleared; long confirmBy; final List<BlockData> checkedStates=new ArrayList<>(); final Map<String,BlockData> palette=new HashMap<>();
        final List<Change> changes=new ArrayList<>(); Future<?> planning;
        int[] pos(Blueprint.Cell p){
            int x=p.x()-width/2, z=p.z();
            return switch(rotation){case 1->new int[]{ax-z,ay+p.y(),az+x};case 2->new int[]{ax-x,ay+p.y(),az-z};case 3->new int[]{ax+z,ay+p.y(),az-x};default->new int[]{ax+x,ay+p.y(),az+z};};
        }
    }
    @Override public void onEnable(){
        saveDefaultConfig();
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
        var command=Objects.requireNonNull(getCommand("aibuild"));
        command.setExecutor(this);
        command.setTabCompleter((sender,ignored,alias,args)->{
            if(!sender.hasPermission("aibuild.use"))return List.of();
            var choices=BuildHelp.topics(sender.hasPermission("aibuild.ai"),sender.hasPermission("aibuild.replace"));
            if(args.length==2&&args[0].equalsIgnoreCase("help"))
                return choices.stream().filter(t->Set.of("site","presets","ai","replace").contains(t)
                    &&t.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
            if(args.length!=1)return List.of();
            var first=new ArrayList<>(choices);
            first.removeAll(List.of("site","presets"));
            first.addAll(List.of("Christmas","Tuscan","fort","watchtower","imagine"));
            return first.stream().filter(t->t.toLowerCase(Locale.ROOT).startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        });
        getServer().getPluginManager().registerEvents(this,this);
        getServer().getScheduler().runTaskTimer(this,this::tick,1,1);
    }
    private int clamp(int i,int min,int max){return Math.max(min,Math.min(i,max));}
    @Override public void onDisable(){if(pool!=null)pool.shutdownNow();for(Job j:jobs.values())if(j.bar!=null)j.bar.removeAll();jobs.clear();history.clear();}
    @EventHandler public void quit(PlayerQuitEvent e){Job j=jobs.get(e.getPlayer().getUniqueId());if(j!=null)stop(j,"Stopped on disconnect.",true);}
    @Override public boolean onCommand(CommandSender s,Command cmd,String label,String[] args){
        if(!(s instanceof Player p)){s.sendMessage("Stand on-site and run this command as a player.");return true;}
        if(!p.hasPermission("aibuild.use")){p.sendMessage("No permission to build.");return true;}
        String prompt=String.join(" ",args).trim(); UUID id=p.getUniqueId(); Job running=jobs.get(id);
        if(prompt.equalsIgnoreCase("status")){p.sendMessage(running==null?"No active build.":running.bar.getTitle());return true;}
        if(prompt.equalsIgnoreCase("cancel")){if(running==null)p.sendMessage("No active build.");else stop(running,"Cancelled. Use /aibuild undo to reverse placed blocks.",true);return true;}
        if(prompt.equalsIgnoreCase("confirm")){
            if(running==null||running.phase!=Phase.CONFIRM){p.sendMessage("No replacement preview to confirm.");return true;}
            if(!p.hasPermission("aibuild.replace")||!p.getWorld().getUID().equals(running.world)||System.nanoTime()>=running.confirmBy){stop(running,"Replacement preview is no longer valid.",false);return true;}
            int[] a=corner(running,false), b=corner(running,true);
            BoundingBox area=new BoundingBox(Math.min(a[0],b[0]),Math.min(a[1],b[1]),Math.min(a[2],b[2]),Math.max(a[0],b[0])+1,Math.max(a[1],b[1])+1,Math.max(a[2],b[2])+1);
            if(p.getWorld().getPlayers().stream().anyMatch(pl->pl.getGameMode()!=GameMode.SPECTATOR&&pl.getBoundingBox().overlaps(area))){
                p.sendMessage("Someone is inside the previewed build volume. Step outside before confirming.");return true;
            }
            begin(running);progress(running);
            p.sendMessage("Replacing the previewed area from the bottom up.");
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
                    deliver(()->ready(j,dims.width(),dims.depth(),dims.height(),"AI design "+dims.label(),blocks.size(),cells,"",false));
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
                    catch(Exception ex){if(!recognized)throw new IllegalArgumentException("AI could not map that brief. Try a fort, cottage, watchtower or Christmas village.");d=Design.parse(brief,null,null,null);note="AI unavailable; using the recognized local design. ";}
                }else d=Design.parse(brief,null,null,null);
                List<Blueprint.Cell> blueprint=Blueprint.compile(d).cells();
                boolean winter=replace&&d.kind()==Design.Kind.WINTER_VILLAGE;
                List<Blueprint.Cell> cells=winter?PlacementPolicy.winterFootprint(d,blueprint):replace?PlacementPolicy.volume(d,blueprint):blueprint;
                Design chosen=d;String intro=note;
                deliver(()->ready(j,chosen.width(),chosen.depth(),chosen.height(),chosen.label(),blueprint.size(),cells,intro,winter));
            }catch(Exception ex){String msg=ex instanceof IllegalArgumentException?ex.getMessage():"Could not draft this structure.";deliver(()->{if(jobs.get(id)==j)stop(j,msg,false);});}
        });return true;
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
    private void begin(Job j){j.phase=Phase.BUILD;last.put(j.id,System.currentTimeMillis());}
    private int[] corner(Job j,boolean far){
        return j.pos(far?new Blueprint.Cell(j.width-1,j.height-1,j.depth-1,"air"):new Blueprint.Cell(0,0,0,"air"));
    }
    private void ready(Job j,int width,int depth,int height,String label,int planned,List<Blueprint.Cell> cells,String intro,boolean winter){
        if(jobs.get(j.id)!=j)return;
        j.width=width;j.depth=depth;j.height=height;j.winterFootprint=winter;j.label=label;j.cells=cells;j.phase=Phase.CHECK;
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
            if(p==null||w==null||p.getWorld()!=w||!p.hasPermission("aibuild.use")||(j.replace&&!p.hasPermission("aibuild.replace"))||(j.freeform&&!p.hasPermission("aibuild.ai"))){stop(j,"Stopped: player, permission or world changed.",true);continue;}
            if(j.phase==Phase.PLANNING)continue;
            if(j.phase==Phase.CONFIRM){if(System.nanoTime()>=j.confirmBy)stop(j,"Replacement preview expired; nothing changed.",false);continue;}
            long started=System.nanoTime();j.ticks++;
            try{
                int writesBefore=j.placed;
                int readLimit=j.phase==Phase.CHECK||j.replace&&j.phase==Phase.BUILD?cap:perSlice;
                for(int i=0;i<readLimit&&j.placed-writesBefore<perSlice&&ops<cap&&System.nanoTime()<end
                    &&jobs.get(j.id)==j&&j.phase!=Phase.CONFIRM;i++,ops++)step(j,p,w);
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
            if(b.getBlockData().equals(c.after)){
                if(c.before.getMaterial().isSolid()&&overlapsPlayer(b)){stop(j,"Undo paused: step outside the affected blocks and run /aibuild undo again.",true);return;}
                var event=new org.bukkit.event.block.BlockBreakEvent(b,p);Bukkit.getPluginManager().callEvent(event);
                if(!event.isCancelled()&&b.getBlockData().equals(c.after)){b.setBlockData(c.before,false);j.placed++;}else j.skipped++;
            }else j.skipped++;
            j.index--;return;
        }
        int idx=j.phase==Phase.CHECK?j.checked:j.index;
        if(idx>=j.cells.size()){
            if(j.phase==Phase.CHECK){
                if(j.replace){
                    int[] a=corner(j,false), b=corner(j,true);
                    j.phase=Phase.CONFIRM;j.confirmBy=System.nanoTime()+TimeUnit.SECONDS.toNanos(60);progress(j);
                    p.sendMessage("Replace "+j.label+" at "+Arrays.toString(a)+" to "+Arrays.toString(b)+": "+j.overwritten+" blocks overwritten, "+j.cleared+" cleared. Step outside and type /aibuild confirm within 60 seconds. Nothing changed yet.");
                    if(j.winterFootprint)p.sendMessage("Village replacement covers the snowy ground, two blocks of walking space above it, and planned structures. Other space stays untouched.");
                }else{begin(j);progress(j);p.sendMessage("Site clear. Building bottom-up, one layer at a time.");}
            }else stop(j,"Built "+j.label+": "+j.placed+" blocks changed. /aibuild undo",true);
            return;
        }
        var cell=j.cells.get(idx);int[] q=j.pos(cell);int x=q[0],y=q[1],z=q[2];
        if(!inSite(w,x,y,z)){stop(j,"Stopped: site crosses an unloaded chunk, world height or border. Move closer or use a smaller site. /aibuild help site",true);return;}
        Block b=w.getBlockAt(x,y,z);
        BlockData old=b.getBlockData();
        if(!PlacementPolicy.canPlace(old.getMaterial(),j.replace)||(j.replace&&!old.getMaterial().isAir()&&(b.getState() instanceof TileState||b.isLiquid()||(old instanceof org.bukkit.block.data.Waterlogged wl&&wl.isWaterlogged())))){
            stop(j,(j.replace?"Won't replace "+old.getMaterial().getKey().getKey()+" at ":"Site occupied at ")+x+" "+y+" "+z+". /aibuild undo restores any partial build.",true);return;
        }
        var data=j.palette.computeIfAbsent(cell.data(),s->{BlockData v=Bukkit.createBlockData("minecraft:"+s);v.rotate(StructureRotation.values()[j.rotation]);return v;});
        if(j.phase==Phase.CHECK){
            if(j.replace){
                j.checkedStates.add(old);
                if(!old.getMaterial().isAir()&&!old.equals(data)){
                    if(data.getMaterial().isAir())j.cleared++;else j.overwritten++;
                }
            }
            j.checked++;return;
        }
        if(j.replace&&!old.equals(j.checkedStates.get(idx))){
            stop(j,"Site changed after the check; /aibuild undo restores the partial build.",true);return;
        }
        if(j.replace&&(old.equals(data)||(old.getMaterial().isAir()&&data.getMaterial().isAir()))){j.index++;return;}
        boolean replacing=!old.getMaterial().isAir();
        if((j.replace||j.freeform)&&data.getMaterial().isSolid()&&overlapsPlayer(b)){
            stop(j,"A player is inside the build footprint. Step aside and use /aibuild undo before retrying.",true);return;
        }
        if(replacing){
            var event=new org.bukkit.event.block.BlockBreakEvent(b,p);
            Bukkit.getPluginManager().callEvent(event);
            if(event.isCancelled()||!old.equals(b.getBlockData())){
                stop(j,"Terrain replacement refused or site changed; /aibuild undo restores the partial build.",true);return;
            }
        }
        if(data.getMaterial().isAir()){
            b.setBlockData(data,false);
            j.changes.add(new Change(x,y,z,old,data));j.index++;j.placed++;return;
        }
        var previous=b.getState();
        // Bukkit's placement contract exposes the candidate state and its original snapshot.
        // A wall torch has a block form but no inventory item; use its matching handheld form.
        Material item=data.getMaterial()==Material.WALL_TORCH?Material.TORCH:data.getMaterial();
        if(!item.isItem())throw new IllegalArgumentException("No placement item for "+data.getMaterial());
        b.setBlockData(data,false);
        boolean accepted=false;
        try{
            var event=new BlockPlaceEvent(b,previous,b.getRelative(BlockFace.DOWN),new ItemStack(item),p,true,EquipmentSlot.HAND);
            Bukkit.getPluginManager().callEvent(event);accepted=!event.isCancelled()&&event.canBuild()&&b.getBlockData().equals(data);
        }finally{if(!accepted&&b.getBlockData().equals(data))b.setBlockData(old,false);}
        if(!accepted){stop(j,"Placement refused or site changed; /aibuild undo restores the partial build.",true);return;}
        j.changes.add(new Change(x,y,z,old,data));j.index++;j.placed++;
    }
    private void progress(Job j){
        if(j.phase==Phase.PLANNING)return;
        if(j.phase==Phase.CONFIRM){j.bar.setTitle("Ready to replace · /aibuild confirm or cancel");j.bar.setProgress(1);return;}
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
            if(!changes.isEmpty()){history.remove(j.id);history.put(j.id,new Record(j.world,List.copyOf(changes)));while(history.size()>undoLimit)history.remove(history.keySet().iterator().next());}
        }
        var p=Bukkit.getPlayer(j.id);if(p!=null)p.sendMessage(msg);
        getLogger().info("Architect "+j.phase+" placed="+j.placed+" changed="+j.skipped+" ticks="+j.ticks+" priorSlices[<=0.5,1.5,3,10,50,>50ms]="+Arrays.toString(j.latency)+" priorMaxSliceUs="+(j.worst/1000)+" · "+msg);
    }
}
