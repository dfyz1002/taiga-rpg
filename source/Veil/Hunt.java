package veil;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.attribute.*;
import net.minecraft.entity.damage.*;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.*;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import java.util.*;
import java.nio.file.*;

public final class Hunt implements ModInitializer {
 static SoundEvent effect(String name){
  Identifier key=Identifier.of("taiga_veil",name);
  return Registry.register(Registries.SOUND_EVENT,key,SoundEvent.of(key,38f));
 }
 static final SoundEvent BELLOW=effect("hart"),SCREAM=effect("weaver"),STOMP=effect("stomp"),CLACK=effect("clack");
 static final Identifier H=Identifier.of("taiga_veil","the_hart"), W=Identifier.of("taiga_veil","the_weaver");
 public static final EntityType<Stalker> HART=kind(H,.84f,2.88f,2.38f), WEAVER=kind(W,1.22f,1.23f,.91f);
 static EntityType<Stalker> kind(Identifier id,float x,float y,float eyes){
  return Registry.register(Registries.ENTITY_TYPE,id,EntityType.Builder.<Stalker>create(Stalker::new,SpawnGroup.MONSTER).dimensions(x,y).eyeHeight(eyes).trackingTickInterval(2).maxTrackingRange(8).disableSaving().build(id.toString()));
 }
 static DefaultAttributeContainer.Builder stats(int health,double speed,double atk){
  return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH,health)
   .add(EntityAttributes.GENERIC_FOLLOW_RANGE,56).add(EntityAttributes.GENERIC_MOVEMENT_SPEED,speed)
   .add(EntityAttributes.GENERIC_ATTACK_DAMAGE,atk).add(EntityAttributes.GENERIC_STEP_HEIGHT,1)
   .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE,.85);
 }
 public void onInitialize(){
  FabricDefaultAttributeRegistry.register(HART,stats(34,.245,6));
  FabricDefaultAttributeRegistry.register(WEAVER,stats(22,.287,4));
  ServerTickEvents.END_SERVER_TICK.register(Hunt::tick);
  ServerLifecycleEvents.SERVER_STOPPED.register(server->{active=null;lastNight=Long.MIN_VALUE;});
 }
 static long lastNight=Long.MIN_VALUE;
 static Hunt active;
 final ServerWorld world;
 final UUID prey;
 final List<Stalker> hunters=new ArrayList<>();
 int time,far,breaches;
 public Hunt(){world=null;prey=null;}
 Hunt(ServerPlayerEntity p){prey=p.getUuid();world=p.getServerWorld();}
 static boolean survival(ServerPlayerEntity p){return p!=null&&p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&!p.isSleeping();}
 static boolean eligible(long clock){return clock>=13000 && clock<22100;}
 static boolean roll(net.minecraft.util.math.random.Random random){return random.nextInt(20)==0;}
 static void tick(MinecraftServer server){
  if(server.isDedicated())return;
  var w=server.getOverworld();
  long t=w.getTimeOfDay(),hour=Math.floorMod(t,24000L),day=Math.floorDiv(t,24000L);
  if(active!=null){
   var p=server.getPlayerManager().getPlayer(active.prey);
   if(!survival(p)||p.getWorld()!=w||hour>=23000||hour<13000||w.getDifficulty()==Difficulty.PEACEFUL){active.end(p,"Ночь отступила");return;}
   active.update(p);return;
  }
  if(day==lastNight||!eligible(hour)||server.getTicks()%20!=0||w.getDifficulty()==Difficulty.PEACEFUL)return;
  for(ServerPlayerEntity p:w.getPlayers()){
   if(!survival(p)||!server.isHost(p.getGameProfile()))continue;
   lastNight=day;
   Path file=server.getSavePath(WorldSavePath.ROOT).resolve("veil-night.txt");
   try{
    if(Files.exists(file)&&Long.parseLong(Files.readString(file).trim())>=day)return;
    Files.writeString(file,Long.toString(day));
   }catch(Exception e){System.err.println("Taiga Veil: night skipped, "+e);return;}
   if(roll(w.getRandom())){active=new Hunt(p);active.update(p);}
   return;
  }
 }
 static void sound(ServerPlayerEntity p,SoundEvent e,float v,float pitch){p.playSoundToPlayer(e,SoundCategory.HOSTILE,v,pitch);}
 static void tell(ServerPlayerEntity p,String text){p.sendMessage(Text.literal(text).formatted(Formatting.LIGHT_PURPLE),true);}
 void end(ServerPlayerEntity p,String message){
  for(Stalker m:hunters){m.clear();if(!m.isRemoved()){world.spawnParticles(ParticleTypes.SOUL,m.getX(),m.getY()+.7,m.getZ(),16,.4,.7,.4,.04);m.discard();}}
  if(p!=null&&p.isAlive()){tell(p,message);sound(p,SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,.65f,.7f);}
  active=null;
 }
 void update(ServerPlayerEntity p){
  int t=time++;
  if(t==0||t==110||t==230){
   sound(p,SoundEvents.ENTITY_WARDEN_HEARTBEAT,.85f,.63f+t*.0015f);
   sound(p,t==0?SoundEvents.ENTITY_ENDERMAN_STARE:t==110?SoundEvents.ENTITY_WARDEN_LISTENING_ANGRY:SoundEvents.BLOCK_SCULK_SHRIEKER_SHRIEK,.52f,t==110?.72f:.54f);
   tell(p,t==0?"Туман замер. В нём слышны два сердца…":t==110?"Они идут на твой след. Сталь бессильна.":"V • Используй чары или беги за пределы тумана!");
  }
  if(t==0||t==180||t>=380&&(t-380)%300==0){
   if(!p.hasStatusEffect(StatusEffects.DARKNESS))p.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS,150,0,false,false,false));
  }
  if(t==38||t==168){
   double yaw=Math.toRadians(p.getYaw()+(t==38?-68:63));
   world.playSound(null,p.getX()-Math.sin(yaw)*14,p.getY()+1,p.getZ()+Math.cos(yaw)*14,t==38?BELLOW:SCREAM,SoundCategory.HOSTILE,.92f,t==38?.82f:.86f);
  }
  if(t==90||t==126||t==221||t==252)world.playSound(null,p.getX()+(t<200?-9:7),p.getY(),p.getZ()+6,t<200?STOMP:CLACK,SoundCategory.HOSTILE,.7f,.8f);
  if(t==280){
   double yaw=Math.toRadians(p.getYaw())+world.random.nextDouble()*.8-.4;
   summon(p,HART,yaw);summon(p,WEAVER,yaw+(world.random.nextBoolean()?1:-1)*1.6);
   if(hunters.isEmpty()){end(p,"Туман рассеялся. Здесь им нет пути.");return;}
   sound(p,SoundEvents.ENTITY_WARDEN_EMERGE,.68f,.6f);
   tell(p,"Охота началась  •  магия или бегство");
  }
  if(t<280)return;
  if(t%20==0){
   double distance=hunters.stream().filter(m->m.isAlive()&&!m.isRemoved()).mapToDouble(m->m.squaredDistanceTo(p)).min().orElse(Double.POSITIVE_INFINITY);
   if(Double.isInfinite(distance)){end(p,"Тишина. Охота окончена.");return;}
   if(distance>48*48){far++;if(far==1)tell(p,"Они теряют след. Продолжай бежать!");}else far=0;
   if(far>=8||t>=3880){end(p,"Туман отпустил тебя");return;}
   if(t%120==0)sound(p,SoundEvents.ENTITY_WARDEN_HEARTBEAT,.39f,.8f);
  }
 }
 void summon(ServerPlayerEntity p,EntityType<Stalker> type,double yaw){
  for(int n=0;n<64;n++){
   double a=yaw+n*.27*(n%2==0?1:-1);
   int d=21+world.random.nextInt(13);
   BlockPos xz=p.getBlockPos().add((int)(-Math.sin(a)*d),0,(int)(Math.cos(a)*d));
   if(!world.isChunkLoaded(xz))continue;
   BlockPos at=world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,xz);
   if(Math.abs(at.getY()-p.getY())>13||!world.getWorldBorder().contains(at)||!world.getBlockState(at.down()).isSideSolidFullSquare(world,at.down(),Direction.UP))continue;
   Stalker m=new Stalker(type,world);m.refreshPositionAndAngles(at.getX()+.5,at.getY(),at.getZ()+.5,MathHelper.wrapDegrees((float)Math.toDegrees(a)+180),0);
   if(!world.isSpaceEmpty(m)||world.containsFluid(m.getBoundingBox()))continue;
   m.setTarget(p);m.setPersistent();
   if(world.spawnEntity(m)){hunters.add(m);world.spawnParticles(ParticleTypes.LARGE_SMOKE,m.getX(),m.getY()+1,m.getZ(),28,.55,1,.55,.02);return;}
  }
 }
 public static final class Stalker extends HostileEntity {
  int swing,cooldown,claw,hitFlash;
  BlockPos breaking;
  int work,stage=-1;
  public Stalker(EntityType<? extends HostileEntity> t,World w){super(t,w);experiencePoints=8;}
  boolean tall(){return getType()==HART;}
  public boolean damage(DamageSource src,float amount){
   boolean magic=src.isOf(DamageTypes.INDIRECT_MAGIC)||src.isOf(DamageTypes.MAGIC);
   if(!magic&&!src.isOf(DamageTypes.GENERIC_KILL)&&!src.isOf(DamageTypes.OUT_OF_WORLD)){
    if(src.getAttacker() instanceof ServerPlayerEntity p&&age%4==0){tell(p,"Клинок проходит насквозь. Используй чары [V]");playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,.62f,.5f);}
    return false;
   }
   if(!isAlive())return false;
   boolean ok=super.damage(src,amount);
   if(ok&&magic){
    getWorld().sendEntityStatus(this,(byte)72);
    playSound(SoundEvents.ENTITY_PHANTOM_SWOOP,.63f,tall()?.53f:1.28f);
    if(!isAlive()){clear();dropItem(tall()?Items.ECHO_SHARD:Items.AMETHYST_SHARD);playSound(SoundEvents.ENTITY_WARDEN_DIG,.85f,.56f);}
   }
   return ok;
  }
  public boolean isFireImmune(){return true;}
  public boolean canImmediatelyDespawn(double d){return false;}
  int nextSound;
  protected void playStepSound(BlockPos pos,BlockState st){
   if(age>=nextSound&&!getWorld().isClient){
    nextSound=age+(tall()?10:7);
    playSound(tall()?STOMP:CLACK,tall()?.89f:.59f,(tall()?.75f:.9f)+random.nextFloat()*.23f);
   }
  }
  public void handleStatus(byte status){
   if(status==70)swing=tall()?22:16;
   else if(status==71)claw=12;
   else if(status==72)hitFlash=10;
   else super.handleStatus(status);
  }
  public void tick(){
   super.tick();
   if(getWorld().isClient){
    if(claw>0)claw--;if(swing>0)swing--;if(hitFlash>0)hitFlash--;
    if(age%3==0)getWorld().addParticle(ParticleTypes.ASH,getX()+random.nextGaussian()*.32,getY()+random.nextDouble()*getHeight(),getZ()+random.nextGaussian()*.32,0,-.015,0);
   }
  }
  void clear(){if(breaking!=null)getWorld().setBlockBreakingInfo(getId(),breaking,-1);breaking=null;work=0;stage=-1;}
  void touchDoors(){
   World w=getWorld();
   if(!w.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING))return;
   Box reach=getBoundingBox().expand(.095,.01,.095);
   for(BlockPos b:BlockPos.iterate(BlockPos.ofFloored(reach.minX,reach.minY,reach.minZ),BlockPos.ofFloored(reach.maxX,reach.maxY,reach.maxZ))){
    BlockState state=w.getBlockState(b);
    if(!(state.getBlock() instanceof DoorBlock)||!w.getWorldBorder().contains(b))continue;
    var shape=state.getOutlineShape(w,b);
    if(shape.isEmpty()||!shape.getBoundingBox().offset(b).intersects(reach))continue;
    BlockPos bottom=state.get(DoorBlock.HALF)==net.minecraft.block.enums.DoubleBlockHalf.UPPER?b.down():b.toImmutable();
    clear();
    if(w.breakBlock(bottom,true,this,64)){w.sendEntityStatus(this,(byte)71);playSound(SoundEvents.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR,.85f,.73f);}
   }
  }
  void dig(LivingEntity p){
   World w=getWorld();
   if(active==null||active.breaches>=4||!w.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)){clear();return;}
   Vec3d origin=getPos().add(0,.66,0);
   Vec3d toward=p.getPos().subtract(getPos()).multiply(1,0,1).normalize();
   if(toward.lengthSquared()<.1){clear();return;}
   BlockPos target=null;
   for(int i=0;i<Math.ceil(getHeight());i++){
    Vec3d start=origin.add(0,i,0);
    var hit=w.raycast(new RaycastContext(start,start.add(toward.multiply(1.68)),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,this));
    if(hit.getType()==HitResult.Type.BLOCK){target=hit.getBlockPos();break;}
   }
   if(target==null){clear();return;}
   BlockState b=w.getBlockState(target);
   if(!breakable(b)||b.hasBlockEntity()||!w.getWorldBorder().contains(target)){clear();return;}
   if(!target.equals(breaking)){clear();breaking=target;}
   int duration=b.isOf(Blocks.GLASS)||b.isOf(Blocks.GLASS_PANE)?50:b.isOf(Blocks.STONE)||b.isOf(Blocks.COBBLESTONE)?140:90;
   work++;
   int crack=10*work/duration;
   if(crack!=stage){stage=crack;w.setBlockBreakingInfo(getId(),target,Math.min(crack,9));}
   if(work%16==1){w.sendEntityStatus(this,(byte)71);playSound(b.getSoundGroup().getHitSound(),.95f,.6f);playSound(tall()?STOMP:CLACK,.65f,.7f);}
   if(work>=duration){
    clear();
    if(w.getBlockState(target).equals(b)&&w.breakBlock(target,true,this,64))active.breaches++;
   }
  }
  static boolean breakable(BlockState b){
   return b.isIn(BlockTags.PLANKS)||b.isOf(Blocks.GLASS)||b.isOf(Blocks.GLASS_PANE)||b.isOf(Blocks.DIRT)||b.isOf(Blocks.COBBLESTONE)||b.isOf(Blocks.STONE);
  }
  protected void mobTick(){
   super.mobTick();
   if(active==null||active.world!=getWorld()||!active.hunters.contains(this)){clear();discard();return;}
   var p=active.world.getServer().getPlayerManager().getPlayer(active.prey);
   if(!survival(p)||p.getWorld()!=getWorld())return;
   touchDoors();setTarget(p);
   getLookControl().lookAt(p,40,45);
   double dx=p.getX()-getX(),dz=p.getZ()-getZ(),dist=squaredDistanceTo(p);
   float yaw=(float)Math.toDegrees(Math.atan2(-dx,dz));
   setYaw(yaw);bodyYaw=yaw;
   if(isTouchingWater())getJumpControl().setActive();
   if(cooldown>0)cooldown--;
   if(age%(tall()?284:243)==(tall()?15:115))playSound(tall()?BELLOW:SCREAM,.87f,.88f+random.nextFloat()*.2f);
   if(age%115==0)playSound(tall()?SoundEvents.ENTITY_WARDEN_LISTENING:SoundEvents.ENTITY_SPIDER_AMBIENT,.65f,.52f);
   boolean sees=canSee(p);double reach=tall()?2.65:2.25;
   if(swing>0){
    swing--;
    if(swing==6&&dist<reach*reach&&sees)tryAttack(p);
    if(swing==0)cooldown=tall()?35:27;
    return;
   }
   if(dist<reach*reach&&sees){
    clear();getNavigation().stop();
    if(cooldown==0){swing=tall()?22:16;getWorld().sendEntityStatus(this,(byte)70);playSound(SoundEvents.ENTITY_PHANTOM_SWOOP,.8f,tall()?.52f:1.35f);}
    return;
   }
   if(age%10==0)getNavigation().startMovingTo(p,1.0);
   if(getNavigation().isIdle()&&dist>2)getMoveControl().moveTo(p.getX(),p.getY(),p.getZ(),.92);
   if(!sees&&(horizontalCollision||getNavigation().isIdle()||breaking!=null))dig(p);else clear();
  }
 }
}
