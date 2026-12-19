/* Run ONLY against a disposable, loopback, offline-mode flat Paper fixture. Requires
 * minecraft-protocol installed separately, and an offline OP named ArchitectQA. */
const assert=require('node:assert/strict'),fs=require('node:fs');
const mc=require(process.env.MC_PROTOCOL||'minecraft-protocol');
const port=Number(process.env.FIXTURE_PORT||25647);
const client=mc.createClient({host:'127.0.0.1',port,username:'ArchitectQA',version:'26.1.2',auth:'offline'});
const sleep=ms=>new Promise(r=>setTimeout(r,ms));
const events=[],bars=[];let blockPackets=0;
const flat=x=>x==null?'':typeof x==='string'?x:typeof x!=='object'?'':Object.values(x).map(flat).filter(Boolean).join(' ');
client.on('system_chat',p=>{let s=flat(p.content).replace(/\s+/g,' ');events.push(s);console.log('CHAT',s);});
client.on('boss_bar',p=>{if(p.title)bars.push(flat(p.title));});
client.on('packet',(_,m)=>{if(['block_change','multi_block_change','section_blocks_update'].includes(m.name))blockPackets++;});
client.on('error',e=>{console.error(e);process.exitCode=1;});
async function waitFor(arr,re,from=0,timeout=26000){
 for(let i=0;i<timeout/50;i++){let s=arr.slice(from).find(x=>re.test(x));if(s)return s;await sleep(50);}
 throw Error('Timeout waiting for '+re+': '+JSON.stringify(arr.slice(-4)));
}
async function cmd(s,re,t){let start=events.length;client.chat('/'+s);if(re)return waitFor(events,re,start,t);await sleep(180);}
client.on('playerJoin',async()=>{
 try{
  await sleep(1800);
  await cmd('tp @s 0 70 0 0 0',/Teleported|teleport/i); await sleep(1300);
  await cmd('aibuild fort 4x3x2',/needs width/);
  await cmd('aibuild spaceship',/No local match/);
  await cmd('setblock -10 70 3 diamond_block',/Changed|setblock.success/i);
  await cmd('aibuild small alpine fort 21x19x12',/Site occupied/);
  await cmd('execute if block -10 70 3 diamond_block run tellraw @s "OBSTACLE_SAFE"',/OBSTACLE_SAFE/);
  await cmd('setblock -10 70 3 air',/Changed|setblock.success/i);
  let b0=bars.length,pk=blockPackets,start=Date.now();
  await cmd('aibuild small alpine fort 21x19x12',/Preview ready/,40000);
  await cmd('execute if block -10 70 3 air run tellraw @s "PREVIEW_SAFE"',/PREVIEW_SAFE/);
  start=Date.now();
  await cmd('aibuild confirm',/Built alpine fort/,40000);
  const buildMs=Date.now()-start;
  let count=bars.slice(b0).map(x=>x.match(/layer (\d+)\/(\d+) .*? (\d+)\/(\d+) checked or applied/i)).filter(Boolean);
  assert.ok(count.length>3,'must receive intermediate bossbar counts');assert.ok(count.some(m=>Number(m[3])>0&&Number(m[3])<Number(m[4])));
  assert.ok(new Set(count.map(m=>m[1])).size>=5,'distinct vertical layers');
  for(let i=1;i<count.length;i++)assert.ok(Number(count[i][3])>=Number(count[i-1][3]));
  assert.ok(blockPackets>pk,'must receive actual block changes');const changes=blockPackets-pk;
  await cmd('execute if block -10 81 3 chiseled_stone_bricks run tellraw @s "CRENELLATION_OK"',/CRENELLATION_OK/);
  await cmd('execute if block 0 71 3 air run tellraw @s "GATE_OPEN"',/GATE_OPEN/);
  await cmd('setblock -10 70 3 gold_block',/Changed|setblock.success/i);
  await cmd('aibuild undo',/Undo finished/);
  await cmd('execute if block -10 70 3 gold_block run tellraw @s "USER_EDIT_PRESERVED"',/USER_EDIT_PRESERVED/);
  await cmd('execute if block -10 81 3 air run tellraw @s "UNDO_CLEAR"',/UNDO_CLEAR/);
  await cmd('setblock -10 70 3 air',/Changed|setblock.success/i);
  await cmd('tp @s 0 70 0 90 0',/Teleported|teleport/i);
  const b1=bars.length;
  await cmd('aibuild desert cottage 13x11x10',/Preview ready/);
  await cmd('aibuild confirm',/Confirmed/);
  await waitFor(bars,/layer .*? [1-9]\d*\/\d+ checked or applied/i,b1);
  await cmd('aibuild cancel',/Cancelled/);
  await cmd('aibuild undo',/Undo finished/);
  await cmd('aibuild desert cottage 13x11x10',/Preview ready/);
  await cmd('aibuild confirm',/Built desert cottage/);
  // rotation 90 degrees: x=-3-z, z=x-6, west-facing entrance, roof sides point south/north.
  await cmd('execute if block -11 71 -4 crafting_table run tellraw @s "ROTATED_WORKSHOP_OK"',/ROTATED_WORKSHOP_OK/);
  await cmd('execute if block -3 76 -6 acacia_stairs[facing=south] run tellraw @s "ROTATED_ROOF_OK"',/ROTATED_ROOF_OK/);
  console.log('RESULT',JSON.stringify({buildMs,blockChangePackets:changes,bossUpdates:count.length,layers:[...new Set(count.map(m=>Number(m[1])))],total:Number(count.at(-1)[4])}));
 }catch(e){console.error('FAIL',e.message);process.exitCode=1;}finally{client.end();}
});
setTimeout(()=>{console.error('Fixture deadline');process.exit(1);},110000).unref();
