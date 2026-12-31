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
     for(var kb:c.options.allKeys)if(kb.matchesKey(71,0)||kb.matchesKey(86,0))System.out.println("PROBE binding "+kb.getTranslationKey());
     
     System.out.println("PROBE loaded");
     for(Guide.Page[] set:Guide.pages)for(Guide.Page page:set){
      if(Guide.item(page.icon())==Items.AIR)System.out.println("PROBE missing icon "+page.icon());
      int count=c.textRenderer.wrapLines(net.minecraft.text.Text.literal(page.body()),228).size();
      if(count>8)System.out.println("PROBE long "+page.title()+" "+count);
     }
     Guide.run(c,4,2);
     var uuid=c.player.getUuid();var srv=c.getServer();
     srv.execute(()->{var p=srv.getPlayerManager().getPlayer(uuid);var src=p.getCommandSource().withLevel(4);
     for(String cmd:new String[]{"gamemode creative @s","gamerule sendCommandFeedback false","fill ~-4 ~ ~-4 ~4 ~5 ~5 air","fill ~-4 ~-1 ~-4 ~4 ~-1 ~5 stone","time set 1000","setblock ~ ~-1 ~ minecraft:hay_block","give @s egg[custom_data={taiga_egg:1}]","summon uselessreptile:wyvern ~3 ~ ~ {NoAI:1b,Silent:1b}","summon zombie ~ ~ ~4 {NoAI:1b,Silent:1b}","place template taiga:red_stockade ~-10 ~ ~12","place template taiga:troll_den ~20 ~ ~-10","place template taiga:iron_hollow ~-32 ~ ~-69"})srv.getCommandManager().executeWithPrefix(src,cmd);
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
    if(world==186)c.setScreen(null);
    if(world==195)ScreenshotRecorder.saveScreenshot(c.runDirectory,"world.png",c.getFramebuffer(),t->{});
    if(world==240){
     var srv=c.getServer();var uuid=c.player.getUuid();srv.execute(()->{
      var p=srv.getPlayerManager().getPlayer(uuid);
      System.out.println("PROBE final "+Guide.JSON.toJson(Guide.view)+" hand="+p.getMainHandStack()+" heat="+Guide.s.heat);
      for(var e:p.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.HuskEntity.class,p.getBoundingBox().expand(85),e->true))System.out.println("PROBE camp "+e.getName().getString()+" "+e.getMaxHealth()+" "+e.getScale()+" "+e.getCommandTags());
     });
    }
    if(world>315){System.out.println("PROBE complete");c.scheduleStop();}
   }
   if(age>2200)c.scheduleStop();
  });
 }
}
