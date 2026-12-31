package taiga;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.*;
import net.minecraft.util.Identifier;
public class Probe implements ClientModInitializer {
 int age,world;boolean start,created;
 public void onInitializeClient(){
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   if(++age%100==0)System.out.println("PROBE "+age+" "+(c.currentScreen==null?"game":c.currentScreen.getClass().getName()));
   if(!start&&c.currentScreen instanceof TitleScreen&&c.getOverlay()==null&&age>65){
    start=true;System.out.println("PROBE title "+c.getResourcePackManager().getEnabledIds());
    CreateWorldScreen.create(c,c.currentScreen);
   }
   if(!created&&c.currentScreen instanceof CreateWorldScreen scr&&c.getOverlay()==null){
    created=true;
    try{var m=CreateWorldScreen.class.getDeclaredMethod("method_2736");m.setAccessible(true);m.invoke(scr);}catch(Exception e){e.printStackTrace();}
   }
   if(c.world!=null&&c.player!=null&&c.getServer()!=null&&c.player.age>40){
    world++;
    if(world==5){
     for(var kb:c.options.allKeys)for(int key:new int[]{71,86,75,72,82,88,67,66,78,297,298,59,91,93,39})if(kb.matchesKey(key,0))System.out.println("PROBE binding "+key+" "+kb.getTranslationKey());
     
     System.out.println("PROBE loaded");
     for(Guide.Page[] set:Guide.pages)for(Guide.Page page:set){
      if(Guide.item(page.icon())==Items.AIR)System.out.println("PROBE missing icon "+page.icon());
      int count=c.textRenderer.wrapLines(net.minecraft.text.Text.literal(page.body()),228).size();
      if(count>8)System.out.println("PROBE long "+page.title()+" "+count);
     }
     Guide.run(c,4,2);
     var uuid=c.player.getUuid();var srv=c.getServer();
     srv.execute(()->{var p=srv.getPlayerManager().getPlayer(uuid);var src=p.getCommandSource().withLevel(4);
     for(String cmd:new String[]{"gamemode creative @s","gamerule doDaylightCycle false","weather clear","gamerule sendCommandFeedback false","fill ~-4 ~ ~-4 ~4 ~5 ~5 air","fill ~-4 ~-1 ~-4 ~4 ~-1 ~5 stone","time set 11600","setblock ~ ~-1 ~ minecraft:hay_block","give @s egg[custom_data={taiga_egg:1}]","summon uselessreptile:wyvern ~3 ~ ~ {NoAI:1b,Silent:1b}","summon zombie ~ ~ ~4 {NoAI:1b,Silent:1b}","place template taiga:red_stockade ~-10 ~ ~12","place template taiga:troll_den ~20 ~ ~-10","place template taiga:iron_hollow ~-32 ~ ~-69"})srv.getCommandManager().executeWithPrefix(src,cmd);
     p.addExperienceLevels(6);p.giveItemStack(new ItemStack(Items.SNOWBALL));p.giveItemStack(new ItemStack(Items.AMETHYST_SHARD));System.out.println("PROBE recipes "+srv.getRecipeManager().values().stream().filter(e->e.id().getNamespace().startsWith("taiga")).count());});
    }
    if(world==24){Guide.run(c,1,1);Guide.run(c,0,1);}
    if(world==33)Guide.run(c,2,0);
    if(world==38)System.out.println("PROBE combat "+Guide.view.notice+" cooldown="+Guide.view.cd);
    if(world==245){
     var srv=c.getServer();var uuid=c.player.getUuid();srv.execute(()->{
      var p=srv.getPlayerManager().getPlayer(uuid);
      srv.getCommandManager().executeWithPrefix(p.getCommandSource().withLevel(4),"tp @s ~ ~12 ~15 180 19");
     });
    }
    if(world==275)ScreenshotRecorder.saveScreenshot(c.runDirectory,"mountain.png",c.getFramebuffer(),t->{});
    if(world==280)c.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT);
    if(world==300)ScreenshotRecorder.saveScreenshot(c.runDirectory,"elf.png",c.getFramebuffer(),t->{});
    if(world==36)System.out.println("PROBE state "+Guide.JSON.toJson(Guide.view));
    if(world>=45&&world<185&&world%20==5){Guide.Journal j=new Guide.Journal();j.tab=(world-45)/20;c.setScreen(j);}
    if(world>=45&&world<185&&world%20==19)ScreenshotRecorder.saveScreenshot(c.runDirectory,"tab"+((world-45)/20)+".png",c.getFramebuffer(),t->{});
    if(world==176){Guide.run(c,7,1);Guide.run(c,7,2);Guide.run(c,8,100);Guide.run(c,8,8);Guide.run(c,8,10);Guide.run(c,8,12);Guide.run(c,8,0);}
    if(world==186){c.setScreen(new NorthernUI.Sky());}
    if(world==204)ScreenshotRecorder.saveScreenshot(c.runDirectory,"sky.png",c.getFramebuffer(),t->{});
    if(world==207)c.setScreen(new NorthernUI.Wheel());
    if(world==219)ScreenshotRecorder.saveScreenshot(c.runDirectory,"wheel.png",c.getFramebuffer(),t->{});
    if(world==220)c.setScreen(null);
    if(world==226)ScreenshotRecorder.saveScreenshot(c.runDirectory,"world.png",c.getFramebuffer(),t->{});
    if(world==240){
     var srv=c.getServer();var uuid=c.player.getUuid();srv.execute(()->{
      var p=srv.getPlayerManager().getPlayer(uuid);
      System.out.println("PROBE final "+Guide.JSON.toJson(Guide.view)+" hand="+p.getMainHandStack()+" heat="+Guide.s.heat);
      for(var e:p.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.HuskEntity.class,p.getBoundingBox().expand(85),e->true))System.out.println("PROBE camp "+e.getName().getString()+" "+e.getMaxHealth()+" "+e.getScale()+" "+e.getCommandTags());
     });
    }
    if(world==310){
     var srv=c.getServer();var uuid=c.player.getUuid();srv.execute(()->{
      var p=srv.getPlayerManager().getPlayer(uuid);
      p.requestTeleport(p.getX(),p.getY()+45,p.getZ());
      p.getAbilities().flying=true;p.sendAbilitiesUpdate();
      p.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,new ItemStack(Staffs.rods[7]));
      p.giveItemStack(new ItemStack(Items.PACKED_ICE));
     });
    }
    if(world==325)Guide.run(c,0,9);
    if(world==335)Guide.cast.setPressed(true);
    if(world==336)Guide.run(c,6,3);
    if(world==360)ScreenshotRecorder.saveScreenshot(c.runDirectory,"charge.png",c.getFramebuffer(),t->{});
    if(world==365)c.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
    if(world==389)ScreenshotRecorder.saveScreenshot(c.runDirectory,"ice.png",c.getFramebuffer(),t->{});
    if(world==397)Guide.cast.setPressed(false);
    if(world==403)System.out.println("PROBE launch "+Guide.view.active+" mana="+Guide.view.mana+" cooldown="+Guide.view.cd);
    if(world==420){
     var srv=c.getServer();var uuid=c.player.getUuid();srv.execute(()->{
      var p=srv.getPlayerManager().getPlayer(uuid);
      var src=p.getCommandSource().withLevel(4);
      int x=-40;
      for(String site:new String[]{"witch_spire","rune_altar","ice_chapel","hidden_archive","deep_vault"}){
       srv.getCommandManager().executeWithPrefix(src,"place template taiga:"+site+" ~"+x+" ~-4 ~20");
       x+=16;
      }
      System.out.println("PROBE sites "+p.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.HuskEntity.class,p.getBoundingBox().expand(80),e->e.getCommandTags().stream().anyMatch(t->t.startsWith("north_boss_"))).size());
     });
    }
    if(world==452){
     var srv=c.getServer();var uuid=c.player.getUuid();srv.execute(()->{
      var p=srv.getPlayerManager().getPlayer(uuid);
      var src=p.getCommandSource().withLevel(4);
      for(String cmd:new String[]{"fill ~-5 ~-1 ~-5 ~5 ~-1 ~12 stone","fill ~-5 ~ ~-5 ~5 ~5 ~12 air","tp @s ~ ~ ~ 0 12","summon husk ~ ~ ~5 {Tags:[\"target\"],NoAI:1b,Silent:1b,Health:500f,attributes:[{id:\"minecraft:generic.max_health\",base:500d}]}","summon husk ~2 ~ ~4 {Tags:[\"taiga_ally\"],NoAI:1b,Silent:1b}"})srv.getCommandManager().executeWithPrefix(src,cmd);
     });
    }
    if(world>=460&&world<740&&world%10==0){
     int i=(world-460)/10;
     var srv=c.getServer();var uuid=c.player.getUuid();srv.execute(()->{
      var p=srv.getPlayerManager().getPlayer(uuid);
      Guide.s.cd=0;Guide.s.mana=120;Guide.s.known[i]=true;
      if(i==19||i==20)srv.getCommandManager().executeWithPrefix(p.getCommandSource().withLevel(4),"tp @s ~ ~ ~ 0 12");
      var target=p.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.HuskEntity.class,p.getBoundingBox().expand(20),e->e.getCommandTags().contains("target")).stream().findFirst();
      target.ifPresent(e->{e.setVelocity(net.minecraft.util.math.Vec3d.ZERO);e.requestTeleport(p.getX(),p.getY(),p.getZ()+5);});
      boolean ok=North.cast(p,i,1);
      System.out.println("PROBE spell "+i+" ok="+ok+" mana="+Guide.s.mana);
     });
    }
    if(world==755){
     var srv=c.getServer();var uuid=c.player.getUuid();srv.execute(()->{
      var p=srv.getPlayerManager().getPlayer(uuid);
      for(var e:p.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.HuskEntity.class,p.getBoundingBox().expand(30),e->e.getCommandTags().contains("taiga_ally")))System.out.println("PROBE ally "+e.getHealth()+"/"+e.getMaxHealth());
     });
    }
    if(world>=780&&world<1020&&world%10==0){
     int index=(world-780)/10;
     var srv=c.getServer();var uuid=c.player.getUuid();srv.execute(()->{
      var p=srv.getPlayerManager().getPlayer(uuid);
      Guide.s.job=index/3;
      Guide.s.talents=(1<<8)|(1<<9)|(1<<10)|(1<<12);
      Guide.s.mana=120;
      p.setSneaking(index%3==1);
      if(index==15){
       var src=p.getCommandSource().withLevel(4);
       srv.getCommandManager().executeWithPrefix(src,"tp @s ~ ~ ~ 0 12");
       srv.getCommandManager().executeWithPrefix(src,"summon husk ~ ~ ~3 {NoAI:1b,Silent:1b}");
      }
      Combat.ability(p,index%3==2);
      System.out.println("PROBE class "+index+" mana="+Guide.s.mana+" notice="+Guide.s.notice);
      p.setSneaking(false);
     });
    }
    if(world>1050){System.out.println("PROBE complete");c.scheduleStop();}
   }
   if(age>2200)c.scheduleStop();
  });
 }
}
