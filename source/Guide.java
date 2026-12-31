package taiga;
import java.util.*;
import net.minecraft.entity.attribute.*;
import java.util.concurrent.*;
import java.nio.file.*;
import com.google.gson.Gson;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.*;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.server.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.*;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.*;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.hit.*;
import net.minecraft.util.WorldSavePath;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.*;

public class Guide implements ClientModInitializer {
 static final Gson JSON=new Gson();
 record Page(String title,String icon,String body,String mob){}
 static final Page[][] pages=JSON.fromJson(new java.io.InputStreamReader(Objects.requireNonNull(Guide.class.getResourceAsStream("/pages.json")),java.nio.charset.StandardCharsets.UTF_8),Page[][].class);
 static final String[] tabs={"Магия","Навыки","Бестиарий","Ремесло","Сборка","Народ"};
 static final String[] relics={"","minecraft:snowball","minecraft:amethyst_shard","minecraft:golden_apple","myths_of_the_sea:kraken_tentacle","myths_of_the_sea:leviathan_heart"};
 static final String[] rewards={"uselessreptile:wyvern_skin","minecraft:amethyst_shard","minecraft:golden_apple","minecraft:echo_shard"};
 static class State {
  Set<String> seen=new HashSet<>(), gifts=new HashSet<>();
  int[] rank={0,0,0,0};
  boolean[] known={true,false,false,false,false,false};
  int active,points,race=-1;
  transient int turn;
  transient int mana=100,cd,heat;
  transient String notice="";
 }
 static volatile State view=new State();
 static State s;
 static Path save;
 static volatile MinecraftServer last;
 static boolean prompted;
 static boolean dirty;
 static KeyBinding open,cast;
 static String id(ItemStack stack){return Registries.ITEM.getId(stack.getItem()).toString();}
 static Item item(String id){return Registries.ITEM.get(Identifier.of(id));}
 static void note(ServerPlayerEntity p,String text){s.notice=text;p.sendMessage(Text.literal(text),true);}
 public void onInitializeClient(){
  Looks.init();
  net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e,w)->{
   if(e instanceof net.minecraft.entity.projectile.ArrowEntity arrow && w.getServer()==last && s!=null && s.race==2 && arrow.getOwner() instanceof ServerPlayerEntity owner && w.getServer().isHost(owner.getGameProfile()) && arrow.addCommandTag("taiga_archery"))arrow.setDamage(arrow.getDamage()*1.08);
  });
  open=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.taiga.guide",71,"category.taiga"));
  cast=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.taiga.spell",86,"category.taiga"));
  ClientTickEvents.END_CLIENT_TICK.register(c->{
   if(c.player==null||c.world==null){if(last!=null){view=new State();prompted=false;last=null;}return;}
   if(!prompted&&last!=null&&c.getServer()==last&&view.race<0&&c.currentScreen==null&&c.player.age>24){prompted=true;Journal j=new Journal();j.tab=5;c.setScreen(j);}
   if(c.currentScreen==null && open.wasPressed()){run(c,-1,0);c.setScreen(new Journal());}
   if(c.currentScreen==null && cast.wasPressed())run(c,2,0);
   if(c.getServer()!=null&&!c.isPaused()&&c.player.age%10==0)run(c,3,0);
  });
 }
 static void run(MinecraftClient c,int op,int i){
  MinecraftServer server=c.getServer();if(server==null||c.player==null)return;
  UUID user=c.player.getUuid();
  server.execute(()->{
   ServerPlayerEntity p=server.getPlayerManager().getPlayer(user);
   if(p==null)return;
   try{
    if(server!=last){
     save=server.getSavePath(WorldSavePath.ROOT).resolve("taiga-"+user+".json");
     s=Files.exists(save)?JSON.fromJson(Files.readString(save),State.class):new State();
     if(s==null)throw new java.io.IOException("Empty guide");
     last=server;dirty=false;
    }
    if(op==4&&s.race<0&&i>=0&&i<4){s.race=i;dirty=true;origin(p);note(p,"Народ выбран  •  "+pages[5][i].title);}
    if(op==3)tick(p);
    if(op==0&&s.known[i]){s.active=i;dirty=true;note(p,"Выбрано  •  "+pages[0][i].title);}
    if(op==1&&s.rank[i]<3){
     int price=price(s,i);
     if(s.points>0||p.experienceLevel>=price||p.isCreative()){
      if(!p.isCreative()){if(s.points>0)s.points--;else p.addExperienceLevels(-price);}
      s.rank[i]++;dirty=true;note(p,"Навык улучшен  •  "+pages[1][i].title);
     }else note(p,"Нужно уровней опыта: "+price);
    }
    if(op==2)magic(p);
    if(dirty){
     Path tmp=save.resolveSibling(save.getFileName()+".tmp");
     Files.writeString(tmp,JSON.toJson(s));Files.move(tmp,save,StandardCopyOption.REPLACE_EXISTING);dirty=false;
    }
    State copy=JSON.fromJson(JSON.toJson(s),State.class);copy.mana=s.mana;copy.cd=s.cd;copy.notice=s.notice;view=copy;
   }catch(Exception e){System.err.println("Taiga Guide: "+e);p.sendMessage(Text.literal("Не удалось обновить путеводитель"),true);}
  });
 }
 static void tick(ServerPlayerEntity p){
  if(!p.isAlive()||p.isSpectator())return;
  var w=p.getServerWorld();
  s.cd=Math.max(0,s.cd-1);s.mana=Math.min(100+20*s.rank[1],s.mana+3+s.rank[2]);
  for(int j=0;j<p.getInventory().size();j++){
   ItemStack stack=p.getInventory().getStack(j);
   if(stack.isEmpty())continue;
   for(int a=1;a<relics.length;a++)if(!s.known[a]&&id(stack).equals(relics[a])){
    s.known[a]=true;dirty=true;note(p,"Открыта магия  •  "+pages[0][a].title);
   }
  }
  ItemStack egg=p.getMainHandStack();
  var data=egg.get(DataComponentTypes.CUSTOM_DATA);
  if(egg.isOf(Items.EGG)&&data!=null&&data.copyNbt().getBoolean("taiga_egg")&&w.getBlockState(p.getBlockPos().down()).isOf(Blocks.HAY_BLOCK)){
   s.heat++;note(p,"Гнездо  •  "+s.heat*5+"%");
   w.spawnParticles(ParticleTypes.HAPPY_VILLAGER,p.getX(),p.getY()+.5,p.getZ(),3,.4,.4,.4,0);
   if(s.heat>=20){
    Item ready=item("uselessreptile:wyvern_spawn_egg");
    if(ready!=Items.AIR){egg.decrement(1);p.giveItemStack(new ItemStack(ready));note(p,"Виверна готова! ПКМ по земле на открытом месте.");}
    s.heat=0;
   }
  }else s.heat=0;
  origin(p);if(++s.turn%6==0)patrol(p);if(s.turn%2!=0)return;
  for(LivingEntity e:w.getEntitiesByClass(LivingEntity.class,p.getBoundingBox().expand(28),e->e!=p&&e.isAlive())){
   String k=Registries.ENTITY_TYPE.getId(e.getType()).toString();
   for(String kind:new String[]{"orc","goblin","troll"})if(e.getCommandTags().contains(kind))k="taiga:"+kind;
   for(int i=0;i<pages[2].length;i++)if(k.equals(pages[2][i].mob)){
    if(!s.seen.contains(k)&&p.squaredDistanceTo(e)<=784&&p.canSee(e)){
     s.seen.add(k);dirty=true;if(s.seen.size()%3==0)s.points++;
     note(p,"Бестиарий  •  "+pages[2][i].title);
    }
    if(i<4&&e instanceof TameableEntity t&&t.isOwner(p)&&s.gifts.add(k)){
     dirty=true;p.giveItemStack(new ItemStack(item(rewards[i])));s.points++;note(p,"Дружба с драконом  •  +1 очко навыков");
    }
    break;
   }
  }
 }
 static int price(State state,int i){return Math.max(1,state.rank[i]+1-(state.race==0?1:0));}
 static int cost(State state,int i){int v=new int[]{20,25,32,35,40,55}[i];return state.race==2?Math.round(v*.9f):v;}
 static void magic(ServerPlayerEntity p){
  if(!p.isAlive()||p.isSpectator())return;
  int i=s.active;
  if(s.cd>0||s.mana<cost(s,i)){note(p,"Мана "+s.mana+"  •  Восстановление "+s.cd*.5+" с");return;}
  var w=p.getServerWorld();
  var fx=switch(i){case 0->ParticleTypes.FLAME;case 1->ParticleTypes.SNOWFLAKE;case 2->ParticleTypes.ELECTRIC_SPARK;case 3->ParticleTypes.HEART;case 4->ParticleTypes.NAUTILUS;default->ParticleTypes.SOUL_FIRE_FLAME;};
  if(i==3)p.heal(6+2*s.rank[3]);
  else if(i==4){
   p.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING,600+s.rank[3]*200));
   p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,600+s.rank[3]*200));
  }else{
   Vec3d from=p.getEyePos(),to=p.raycast(22,1f,false).getPos();
   EntityHitResult hit=ProjectileUtil.raycast(p,from,to,new Box(from,to).expand(1.5),e->e instanceof LivingEntity&&e.isAlive()&&!e.isTeammate(p)&&!(e instanceof net.minecraft.entity.player.PlayerEntity)&&!(e instanceof TameableEntity pet&&pet.isTamed())&&(e instanceof HostileEntity||Registries.ENTITY_TYPE.getId(e.getType()).getNamespace().matches("myths_of_the_sea|uselessreptile")),from.squaredDistanceTo(to));
   if(hit==null){note(p,"Наведи прицел на чудовище в пределах 22 блоков");return;}
   LivingEntity target=(LivingEntity)hit.getEntity();
   if(!target.damage(p.getDamageSources().indirectMagic(p,p),new int[]{5,4,8,0,0,13}[i]+s.rank[0]*2)){note(p,"Цель защищена");return;}
   if(i==0)target.setOnFireFor(3);
   if(i==1)target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,100,2));
   if(i==5)p.heal(3+s.rank[3]);
   for(int a=0;a<27;a++){Vec3d pos=from.lerp(hit.getPos(),a/26.0);w.spawnParticles(fx,pos.x,pos.y,pos.z,2,.05,.05,.05,0);}
  }
  w.spawnParticles(fx,p.getX(),p.getY()+1,p.getZ(),12,.5,.5,.5,.02);
  w.playSound(null,p.getBlockPos(),SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,SoundCategory.PLAYERS,1f,.7f+i*.12f);
  s.mana-=cost(s,i);s.cd=5;note(p,pages[0][i].title+"  •  Мана "+s.mana);
 }
  static void patrol(ServerPlayerEntity p){
  var w=p.getServerWorld();
  for(var mob:w.getEntitiesByClass(net.minecraft.entity.mob.HuskEntity.class,p.getBoundingBox().expand(84),m->m.getCommandTags().contains("taiga_scout"))){
   String home=mob.getCommandTags().stream().filter(t->t.startsWith("outpost_")).findFirst().orElse(null);
   if(home==null){BlockPos b=mob.getBlockPos();
    if(mob.getCommandTags().contains("goblin")){
     for(int q=0;q<4;q++){
      int dx=new int[]{0,-1,0,1}[q],dz=new int[]{1,0,-1,0}[q];
      if(w.getBlockState(b.add(dx*10+dz,0,dz*10+dx)).isOf(Blocks.RAIL)||w.getBlockState(b.add(dx*10-dz,0,dz*10-dx)).isOf(Blocks.RAIL)){mob.addCommandTag("dir_"+q);break;}
     }
    }
    mob.addCommandTag("outpost_"+b.getX()+"_"+b.getY()+"_"+b.getZ());continue;}
   String[] fields=home.split("_");if(fields.length!=4)continue;
   BlockPos b=new BlockPos(Integer.parseInt(fields[1]),Integer.parseInt(fields[2]),Integer.parseInt(fields[3]));
   if(mob.getTarget()!=null&&mob.squaredDistanceTo(b.toCenterPos())<48*48)continue;
   if(mob.getTarget()!=null)mob.setTarget(null);
   boolean cave=mob.getCommandTags().contains("goblin");
   int phase=(int)((w.getTime()/320)%12);
   int[][] route=cave?new int[][]{{0,4},{0,10},{0,15},{0,19},{0,10},{0,4}}:new int[][]{{0,8},{0,16},{12,18},{20,8},{15,0},{9,0}};
   int dx=phase<6?route[phase][0]:0,dz=phase<6?route[phase][1]:0;
   if(cave){
    for(String t:mob.getCommandTags())if(t.startsWith("dir_")){int q=Integer.parseInt(t.substring(4));dx=dz*(q==1?-1:q==3?1:0);dz=dz*(q==0?1:q==2?-1:0);}
   }
   BlockPos goal=b.add(dx,0,dz);
   if(!w.isChunkLoaded(goal))continue;
   if(!cave&&phase<6)goal=w.getTopPosition(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,goal);
   if(mob.squaredDistanceTo(goal.toCenterPos())>8)mob.getNavigation().startMovingTo(goal.getX()+.5,goal.getY(),goal.getZ()+.5,.87);
  }
 }
 static void origin(ServerPlayerEntity p){
  if(s.race<0)return;
  var attrs=net.minecraft.entity.attribute.EntityAttributes.class;
  double[] scale={1,1.055,1.025,.88};
  mod(p,EntityAttributes.GENERIC_SCALE,scale[s.race]-1,false);
  if(s.race==0)mod(p,EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE,.35,false);
  if(s.race==1){
   mod(p,EntityAttributes.GENERIC_ATTACK_DAMAGE,.75,false);
   mod(p,EntityAttributes.GENERIC_MAX_HEALTH,2,false);
   mod(p,EntityAttributes.GENERIC_JUMP_STRENGTH,.06,true);
  }
  if(s.race==2){
   mod(p,EntityAttributes.GENERIC_MOVEMENT_SPEED,.055,true);
   
  }
  if(s.race==3){
   mod(p,EntityAttributes.PLAYER_BLOCK_BREAK_SPEED,.14,true);
   mod(p,EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE,.12,false);
  }
 }
 static void mod(ServerPlayerEntity p,net.minecraft.registry.entry.RegistryEntry<EntityAttribute> attr,double amount,boolean mult){
  var a=p.getAttributeInstance(attr);var key=Identifier.of("taiga","folk");
  if(a!=null&&!a.hasModifier(key))a.addTemporaryModifier(new EntityAttributeModifier(key,amount,mult?EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL:EntityAttributeModifier.Operation.ADD_VALUE));
 }

 static class Journal extends Screen {
  int tab=0,idx=0,start=0,confirm=-1;
  static final int gold=0xffebc587,ivory=0xfff0e9da,green=0xff98d9c0,gray=0xffa0b7bc;
  Journal(){super(Text.literal("Путеводитель Тайги"));}
  float scale(){return Math.min(1.12f,Math.min((width-6)/420f,(height-6)/244f));}
  int local(double val,int dim,int half){return (int)((val-dim/2f)/scale()+half);}
  String shortText(String s,int n){return textRenderer.getWidth(s)>n?textRenderer.trimToWidth(s,n-9)+"…":s;}
  void write(DrawContext d,String s,int x,int y,int c){d.drawText(textRenderer,s,x,y,c,false);}
  boolean locked(int i){return tab==2&&!view.seen.contains(pages[tab][i].mob);}
  public boolean shouldPause(){return false;}
  public boolean keyPressed(int key,int scan,int mods){
   if(open.matchesKey(key,scan)){close();return true;}
   if(key==264||key==265){idx=Math.clamp(idx+(key==264?1:-1),0,pages[tab].length-1);start=Math.clamp(start,idx-6,idx);return true;}
   return super.keyPressed(key,scan,mods);
  }
  public boolean mouseScrolled(double x,double y,double h,double v){start=Math.clamp(start-(int)Math.signum(v),0,Math.max(0,pages[tab].length-7));return true;}
  public boolean mouseClicked(double x,double y,int b){
   int a=local(x,width,210),r=local(y,height,122);
   if(a>393&&r<26){close();return true;}
   if(r>=29&&r<50&&a>=10&&a<406){confirm=-1;tab=(a-10)/66;start=idx=0;return true;}
   if(a>=10&&a<151&&r>=56&&r<210){int n=start+(r-56)/22;if(n<pages[tab].length)idx=n;return true;}
   if(a>=169&&a<400&&r>=187&&r<=208&&client.getServer()!=null){if(tab<=1)run(client,tab,idx);if(tab==5&&view.race<0){if(confirm==idx)run(client,4,idx);else confirm=idx;}}
   return true;
  }
  public void render(DrawContext d,int mx,int my,float delta){
   int a=local(mx,width,210),r=local(my,height,122);
   d.fill(0,0,width,height,0x99050910);
   var m=d.getMatrices();m.push();m.translate(width/2f,height/2f,0);m.scale(scale(),scale(),1);m.translate(-210,-122,0);
   d.fillGradient(0,0,420,244,0xff142831,0xff0c151e);d.drawBorder(0,0,420,244,0xffb5945d);d.drawBorder(3,3,414,238,0xff445052);
   write(d,"ТАЙГА   /   Путеводитель",13,12,gold);
   write(d,"Мана "+view.mana,224,12,green);d.fill(277,14,334,18,0xff344354);d.fill(277,14,277+57*view.mana/(100+20*view.rank[1]),18,0xff65d5ca);
   write(d,"Очки "+view.points,165,12,gold);write(d,"×",399,11,ivory);
   for(int i=0;i<6;i++){
    int x=10+i*66;boolean on=tab==i;
    d.fill(x,29,x+65,49,on?0xff34534e:0xff1d333e);
    d.drawCenteredTextWithShadow(textRenderer,tabs[i],x+32,35,on?gold:ivory);
    if(on)d.fill(x,48,x+65,50,gold);
   }
   Page[] list=pages[tab];
   for(int j=0;j<7&&start+j<list.length;j++){
    int i=start+j,y=56+j*22;
    boolean pick=i==idx;
    d.fill(10,y,148,y+20,pick?0xff31504d:(a<150&&r>=y&&r<y+20?0xff28404b:0xff192b36));
    if(pick)d.fill(10,y,12,y+20,gold);
    if(locked(i))write(d,"?    Запись "+(i+1),19,y+6,gray);
    else{
     d.drawItem(new ItemStack(item(list[i].icon)),15,y+2);
     write(d,shortText(list[i].title,109),35,y+6,pick?gold:ivory);
    }
   }
   if(list.length>7)d.fill(150,56+131*start/(list.length-7),152,76+131*start/(list.length-7),gold);
   d.fill(158,56,410,211,0xff11212b);
   Page page=list[idx];boolean hidden=locked(idx);
   write(d,hidden?"Неизвестное существо":page.title,169,66,gold);d.fill(169,80,399,81,0xff52615d);
   String desc=hidden?"Запись откроется, когда ты увидишь это существо с расстояния до 28 блоков.\n\nКаждые три открытия дают одно очко навыков.":page.body;
   int y=89;
   for(var line:textRenderer.wrapLines(Text.literal(desc),228)){if(y>(tab<2||tab==5?175:199))break;d.drawText(textRenderer,line,169,y,ivory,false);y+=11;}
   if(tab<2||tab==5){
    int n=tab==1?view.rank[idx]:0;
    String label=tab==0?(!view.known[idx]?"Ещё не изучено":view.active==idx?"Выбрано  •  "+cost(view,idx)+" маны":"Выбрать  •  "+cost(view,idx)+" маны"):(n==3?"Высший ранг  III":"Улучшить "+n+"/3   •   "+(view.points>0?"1 очко":price(view,idx)+" ур. опыта"));
    if(tab==5)label=view.race<0?(confirm==idx?"Подтвердить выбор навсегда":"Выбрать народ"):"Твой народ  •  "+pages[5][view.race].title;
    d.fill(169,187,399,207,r>=187&&r<207&&a>=169&&a<399?0xff397462:0xff28554e);
    d.drawCenteredTextWithShadow(textRenderer,label,284,193,green);
   }
   d.fill(11,216,409,217,0xff41525a);
   write(d,tab==2?"Открыто "+view.seen.size()+" / "+list.length:(idx+1)+" / "+list.length,14,224,gray);
   String status=client.getServer()==null?"На сервере доступен только справочник":(tab<2&&!view.notice.isBlank()?view.notice:"Колесо мыши  •  Листать     Esc  •  Закрыть");
   write(d,shortText(status,295),108,224,gray);
   m.pop();
  }
 }
}
