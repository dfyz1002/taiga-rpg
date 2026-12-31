package taiga;

import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.entity.effect.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.registry.Registries;
import net.minecraft.item.*;
import net.minecraft.util.math.*;
import net.minecraft.util.hit.*;
import net.minecraft.world.RaycastContext;
import net.minecraft.sound.*;
import net.minecraft.particle.*;
import static taiga.Guide.*;

final class North {
    record Spell(String name,int school,String mode,int cost,int cd,int range,int radius,int power,String item){}
    static final Spell[] book=JSON.fromJson(new java.io.InputStreamReader(
        Objects.requireNonNull(North.class.getResourceAsStream("/spells.json")),
        java.nio.charset.StandardCharsets.UTF_8),Spell[].class);
    static final String[] schools={"Огонь","Лёд","Молния","Природа","Тьма","Свет","Глубины"};
    static final ParticleEffect[] colors={ParticleTypes.FLAME,new DustParticleEffect(new org.joml.Vector3f(.30f,.84f,1f),.52f),
        ParticleTypes.ELECTRIC_SPARK,ParticleTypes.HAPPY_VILLAGER,ParticleTypes.SOUL_FIRE_FLAME,
        ParticleTypes.END_ROD,ParticleTypes.NAUTILUS};
    static final SoundEvent[] sounds={SoundEvents.ITEM_FIRECHARGE_USE,SoundEvents.BLOCK_GLASS_BREAK,
        SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT,SoundEvents.BLOCK_AZALEA_LEAVES_BREAK,SoundEvents.ENTITY_ENDERMAN_TELEPORT,
        SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,SoundEvents.ENTITY_PLAYER_SPLASH};
    record Mark(int element,int until,int resist){}
    record Flight(int spell,Vec3d pos,Vec3d step,int remaining,float power,double radius){}
    static final Map<UUID,Mark> marks=new HashMap<>();
    static final List<Flight> flights=new ArrayList<>();
    static ServerWorld world;
    static int time,holding=-1,pulses,heldTicks;
    static final int[] attuned={-1,-1,1,0,2,3,4,6,-1};
    static void reset(){
        marks.clear(); flights.clear(); holding=-1; time=0; world=null;
        Combat.clear(); Sanctuary.reset();
    }
    static int rod(Progress v){return v.staff<0?-1:v.staff/3;}
    static int tier(Progress v){return v.staff<0?0:v.staff%3;}
    static int price(Progress v,int i){
        float factor=(v.race==2?.9f:1)*(rod(v)==0?.9f:1)*(tier(v)==1?.78f:tier(v)==2?1.18f:1);
        if(v.mastery[i]>=12)factor*=.85f;
        if(v.spec(6,0)&&v.staff>=0)factor*=.65f;
        if(v.spec(0,1))factor*=.7f;
        return Math.max(1,Math.round(book[i].cost*factor));
    }
    static int chargeTime(Progress v){return tier(v)==1?12:tier(v)==2?32:22;}
    static boolean enemy(ServerPlayerEntity p,Entity e){
        if(!(e instanceof LivingEntity l)||!l.isAlive()||l.isTeammate(p)||l instanceof net.minecraft.entity.player.PlayerEntity
            ||l instanceof TameableEntity t&&t.isTamed()||l.getCommandTags().contains("taiga_ally"))return false;
        String ns=Registries.ENTITY_TYPE.getId(l.getType()).getNamespace();
        return l instanceof HostileEntity||ns.equals("myths_of_the_sea")||ns.equals("uselessreptile");
    }
    static LivingEntity aim(ServerPlayerEntity p,int range){
        Vec3d a=p.getEyePos(),b=p.raycast(range,1,false).getPos();
        var hit=ProjectileUtil.raycast(p,a,b,new Box(a,b).expand(1),e->enemy(p,e),a.squaredDistanceTo(b));
        return hit==null?null:(LivingEntity)hit.getEntity();
    }
    static boolean clear(ServerPlayerEntity p,Vec3d a,Vec3d b){
        return p.getWorld().raycast(new RaycastContext(a,b,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p)).getType()==HitResult.Type.MISS;
    }
    static List<LivingEntity> around(ServerPlayerEntity p,Vec3d a,double r){
        var list=p.getServerWorld().getEntitiesByClass(LivingEntity.class,new Box(a,a).expand(r+1),
            e->enemy(p,e)&&e.getBoundingBox().getCenter().squaredDistanceTo(a)<=r*r&&clear(p,a,e.getEyePos()));
        list.sort(Comparator.comparingDouble(e->e.squaredDistanceTo(a)));
        return list.subList(0,Math.min(list.size(),10));
    }
    static void spark(ServerWorld w,int school,Vec3d v,int n){
        if(NorthernUI.density==0||NorthernUI.density==1&&n==1&&w.random.nextBoolean())return;
        w.spawnParticles(colors[school],v.x,v.y,v.z,Math.max(1,n*NorthernUI.density/2),n>1?.24:0,n>1?.28:0,n>1?.24:0,.018);
    }
    static void line(ServerWorld w,int school,Vec3d from,Vec3d to){
        int steps=Math.min(24,(int)(from.distanceTo(to)*2)+2);
        for(int i=1;i<=steps;i++){
            Vec3d pos=from.lerp(to,(double)i/steps);
            if(school==2&&i<steps)pos=pos.add(.24*Math.sin(i*12.7),.28*Math.cos(i*5),.3*Math.sin(i*7));
            spark(w,school,pos,1);
        }
    }
    static void ring(ServerWorld w,int school,Vec3d a,double r,int n){
        for(int k=0;k<n;k++){
            double angle=2*Math.PI*k/n+time*.12;
            spark(w,school,a.add(Math.cos(angle)*r,.12*Math.sin(angle*3),Math.sin(angle)*r),1);
        }
    }
    static void sound(ServerPlayerEntity p,int i,Vec3d v,float volume){
        p.getServerWorld().playSound(null,BlockPos.ofFloored(v),sounds[book[i].school],SoundCategory.PLAYERS,volume,.72f+.09f*(i%9));
    }
    static void learn(ServerPlayerEntity p,ItemStack stack){
        String key=id(stack);int learned=Sanctuary.scroll(stack);
        for(int i=1;i<book.length;i++){
            if(s.known[i])continue;
            if(i==learned||book[i].item.equals(key)||i==4&&stack.isOf(Items.HEART_OF_THE_SEA)||i==5&&stack.isOf(Items.ENCHANTED_GOLDEN_APPLE)){
                s.known[i]=true;dirty=true;
                note(p,"✦  Открыто  •  "+book[i].name);
                sound(p,i,p.getPos(),.38f);
                ring(p.getServerWorld(),book[i].school,p.getPos().add(0,1,0),.7,12);
            }
        }
    }
    static void tick(ServerPlayerEntity p,int keys){
        if(world!=p.getServerWorld()){reset();world=p.getServerWorld();}
        time++;
        if(!p.isAlive()||p.isSpectator()){holding=-1;flights.clear();s.charge=0;return;}
        s.staff=Staffs.held(p.getMainHandStack());
        if(s.cd>0)s.cd--;
        Combat.tick(p,keys); Sanctuary.tick(p);
        if(time%10==0){
            int gain=3+s.rank[2]+(rod(s)==1?2:0)+(s.job==0?1:0)+(s.has(13)?2:0);
            s.mana=Math.min(s.capacity(),s.mana+gain);
            marks.entrySet().removeIf(x->x.getValue().until<=time&&x.getValue().resist<=time);
            for(var entry:marks.entrySet()){
                if(entry.getValue().until>time&&world.getEntity(entry.getKey()) instanceof LivingEntity e&&e.isAlive())
                    spark(world,entry.getValue().element,e.getEyePos(),3);
            }
        }
        for(int i=flights.size()-1;i>=0;i--){
            Flight f=flights.get(i);
            Flight next=advance(p,f);
            if(next==null)flights.remove(i);else flights.set(i,next);
        }
        if((keys&128)!=0 || holding!=s.active){holding=-1;s.charge=0;}
        boolean down=(keys&1)!=0;
        Spell sp=book[s.active];
        if((keys&2)!=0&&s.cd==0){
            if(sp.mode.equals("charge")||sp.mode.equals("stream")){
                holding=s.active;heldTicks=pulses=0;
            }else cast(p,s.active,0);
        }
        if(holding<0)return;
        heldTicks++;
        s.charge=Math.min(100,heldTicks*100/chargeTime(s));
        if(heldTicks%6==1) sigil(p,sp.school,s.charge/100.0);
        if(sp.mode.equals("stream")){
            if((heldTicks-1)%11==0){
                if(!cast(p,holding,0))down=false;
                pulses++;
            }
            if(!down||pulses>=5){s.cd=sp.cd;holding=-1;s.charge=0;}
        }else if(!down){
            cast(p,holding,s.charge/100f);holding=-1;s.charge=0;
        }
    }
    static void sigil(ServerPlayerEntity p,int school,double fraction){
        Vec3d dir=p.getRotationVec(1),side=new Vec3d(Math.cos(Math.toRadians(p.getYaw())),0,Math.sin(Math.toRadians(p.getYaw())));
        Vec3d up=dir.crossProduct(side).normalize();
        Vec3d pos=p.getEyePos().add(dir.multiply(3.2)).add(0,-.18,0);
        for(int i=0;i<12;i++){
            double a=i*Math.PI/6+time*.16,r=(i%3==0?.58:.42)*(.55+fraction*.6);
            spark(world,school,pos.add(side.multiply(r*Math.cos(a))).add(up.multiply(r*Math.sin(a))),1);
        }
        if(school==1)spark(world,1,pos.add(dir.multiply(1.8)),1);
    }
    static boolean cast(ServerPlayerEntity p,int i,float fraction){
        if(!p.isAlive()||p.isSpectator()||!s.known[i]||s.cd>0)return false;
        world=p.getServerWorld();
        Spell sp=book[i];
        int cost=price(s,i),missing=Math.max(0,cost-s.mana);
        if(missing>0&&(!s.has(3)||p.getHealth()<=1+missing/5f)){note(p,"Нужно маны: "+cost);return false;}
        Vec3d start=p.getEyePos(),dir=p.getRotationVec(1);
        int wand=rod(s);
        boolean charged=sp.mode.equals("charge");
        float scale=(charged?.55f+fraction*.85f:1)*(s.has(2)?1.55f:1)*(tier(s)==2?1.32f:1);
        if(wand==8||wand>=0&&attuned[wand]==sp.school)scale*=1.28f;
        if(sp.school==6&&p.isTouchingWater())scale*=1.4f;
        if(s.mastery[i]>=30&&(sp.mode.equals("guard")||sp.mode.equals("dive")||sp.mode.equals("heal")||sp.mode.equals("revive")))p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE,100,0));
        if(s.mastery[i]>=30||s.spec(0,0)&&sp.school<=2)scale*=1.22f;
        if(s.spec(5,1)&&sp.school==4){scale*=1.6f;p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED,80,2));}
        if(s.job==7&&sp.school==4)scale*=1.25f;
        float power=(sp.power+2*s.rank[0])*scale;
        float heal=(sp.power+2*s.rank[3])*(wand==5?1.4f:1)*(s.job==4||s.spec(3,0)?1.5f:1);
        double radius=sp.radius+(tier(s)==2?1.5:0)+(wand==3&&sp.school==0?1:0);
        switch(sp.mode){
            case "ray","step" -> {
                var target=aim(p,sp.range);
                if(target==null){note(p,"Нужна видимая цель до "+sp.range+" м");return false;}
                if(i==19&&!Combat.behind(p,target)){note(p,"За целью нет места");return false;}
                line(world,sp.school,start,target.getEyePos());
                hit(p,target,i,power,false);
            }
            case "bolt","charge","trap" -> {
                boolean trap=sp.mode.equals("trap");
                var block=p.raycast(sp.range,1,false);
                if(trap&&block.getType()==HitResult.Type.MISS){note(p,"Наведи прицел на блок");return false;}
                if(flights.size()>=8)return false;
                Vec3d pos=trap?block.getPos().subtract(dir.multiply(.15)):start;
                if(trap)line(world,sp.school,start,pos);
                flights.add(new Flight(i,pos,dir.multiply(i==9?2:1),trap?160:sp.range,power,radius));
            }
            case "heal","revive" -> {
                p.heal(i==23&&p.getHealth()<6?heal*1.6f:heal);
                if(i==23)p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION,140,1));
            }
            case "guard" -> {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE,100,0));
                if(i==21)p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION,120,1));
                else p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION,100,1));
            }
            case "dive" -> {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING,600+s.rank[3]*200));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION,600+s.rank[3]*200));
            }
            case "ring","clean","stream" -> {
                if(i==22){
                    p.removeStatusEffect(StatusEffects.POISON);p.removeStatusEffect(StatusEffects.WITHER);
                    p.removeStatusEffect(StatusEffects.WEAKNESS);p.extinguish();
                }
                if(i==17)p.heal(heal);
                Vec3d center=p.getPos().add(0,.7,0);
                ring(world,sp.school,center,radius,26);
                for(var target:around(p,center,radius))hit(p,target,i,power,false);
            }
            default -> throw new IllegalStateException(sp.name);
        }
        if(missing>0)p.setHealth(p.getHealth()-missing/5f);
        s.mana=Math.max(0,s.mana-cost);
        if(!sp.mode.equals("stream"))s.cd=Math.round(sp.cd*(tier(s)==1?.72f:1)*(wand==7&&p.isTouchingWater()?.7f:1));
        if(s.mastery[i]<30){
            s.mastery[i]++;
            if(s.mastery[i]==12||s.mastery[i]==30)note(p,"Мастерство  •  "+sp.name);
            dirty=true;
        }
        if(s.spec(4,0)&&sp.school==3)p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION,120,1));
        if(s.job==6||s.job==2||s.has(14))Combat.imbue=i;
        Sanctuary.ritual(p,sp.school);sound(p,i,start,.55f); spark(world,sp.school,start.add(dir),8);
        if(sp.range==0)ring(world,sp.school,p.getPos().add(0,.4,0),1,16);
        return true;
    }

    static Flight advance(ServerPlayerEntity p,Flight f){
        Spell sp=book[f.spell];
        if(f.remaining<=0||!world.isChunkLoaded(BlockPos.ofFloored(f.pos)))return null;
        if(sp.mode.equals("trap")){
            if(time%5==0){
                ring(world,sp.school,f.pos,.85,10);
                var list=around(p,f.pos,f.radius);
                if(!list.isEmpty()){
                    for(var e:list)hit(p,e,f.spell,f.power,false);
                    ring(world,sp.school,f.pos,f.radius,18);
                    return null;
                }
            }
            return new Flight(f.spell,f.pos,f.step,f.remaining-1,f.power,f.radius);
        }
        var block=world.raycast(new RaycastContext(f.pos,f.pos.add(f.step),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p));
        Vec3d end=block.getPos();
        var collision=ProjectileUtil.raycast(p,f.pos,end,new Box(f.pos,end).expand(1),e->enemy(p,e),f.pos.squaredDistanceTo(end));
        if(collision!=null)end=collision.getPos();
        line(world,sp.school,f.pos,end);
        if(collision!=null||block.getType()!=HitResult.Type.MISS||f.remaining<=f.step.length()+.01){
            Vec3d center=end.subtract(f.step.multiply(.05));
            spark(world,sp.school,center,22);sound(p,f.spell,center,.8f);
            ring(world,sp.school,center,f.radius,18);
            LivingEntity first=collision==null?null:(LivingEntity)collision.getEntity();
            if(first!=null)hit(p,first,f.spell,f.power,true);
            for(var e:around(p,center,f.radius))if(e!=first)hit(p,e,f.spell,f.power,true);
            return null;
        }
        return new Flight(f.spell,end,f.step,f.remaining-(int)Math.round(f.step.length()),f.power,f.radius);
    }
    static void hit(ServerPlayerEntity p,LivingEntity e,int i,float damage,boolean strong){
        if(!enemy(p,e))return;
        int k=book[i].school;
        var old=marks.getOrDefault(e.getUuid(),new Mark(-1,0,0));
        int before=old.until>time?old.element:e.isTouchingWater()?6:-1;
        var reaction=old.resist>time?Elements.Reaction.NONE:Elements.combine(before,k,strong);
        boolean combo=reaction!=Elements.Reaction.NONE;
        if(combo)damage+=s.job==0?4:2;
        if(reaction==Elements.Reaction.SHATTER)damage+=s.has(4)?10:5;
        if(reaction==Elements.Reaction.JUDGMENT)damage+=6;
        if(s.spec(7,0)&&e.hasStatusEffect(StatusEffects.WEAKNESS))damage+=6;
        float prior=e.getHealth();
        if(!e.damage(p.getDamageSources().indirectMagic(p,p),Math.min(42,damage)))return;
        marks.put(e.getUuid(),new Mark(k,time+100,combo?time+60:old.resist));
        spark(world,k,e.getEyePos(),9);
        if(k==0)e.setOnFireFor(3);
        if(k==6)e.extinguish();
        if(k==1)e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,rod(s)==2?140:100,2));
        if(i==15)e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,38,7));
        if(k==4)e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS,100,1));
        if(i==5||i==18)p.heal((i==5?3+s.rank[3]:1)*(rod(s)==6?1.5f:1));
        if(s.has(6)||rod(s)==6||s.spec(7,1))p.heal(Math.min(2,Math.max(0,prior-e.getHealth())*.16f));
        if(rod(s)==8)s.mana=Math.min(s.capacity(),s.mana+2);
        if(i==10||i==25){
            Vec3d pull=p.getPos().subtract(e.getPos()).normalize().multiply(i==25?.65:-.7);
            e.addVelocity(pull.x,.2,pull.z);
        }
        switch(reaction){
            case FREEZE -> {e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,35,9));e.setFrozenTicks(120);}
            case CURSE -> {e.setOnFireFor(6);e.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER,60,0));}
            case BLOOM -> p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION,85,1));
            case STEAM -> {
                if(NorthernUI.density>0)world.spawnParticles(ParticleTypes.CLOUD,e.getX(),e.getY()+1,e.getZ(),14,.7,.5,.7,.04);
                for(var foe:around(p,e.getEyePos(),3))if(foe!=e)foe.damage(p.getDamageSources().indirectMagic(p,p),4);
            }
            case SHATTER -> {e.setFrozenTicks(0);e.removeStatusEffect(StatusEffects.SLOWNESS);ring(world,1,e.getEyePos(),1,15);}
            case JUDGMENT -> line(world,5,e.getEyePos().add(0,6,0),e.getEyePos());
            default -> {}
        }
        if(combo)note(p,"✦ "+new String[]{"","Цепь","Заморозка","Раскол","Пар","Проклятое пламя","Цветение","Небесная кара"}[reaction.ordinal()]);
        if((k==2&&(i==12||rod(s)==4||s.has(5)))||reaction==Elements.Reaction.CHAIN){
            int left=(i==12?2:1)+(s.has(5)?2:0)+(reaction==Elements.Reaction.CHAIN?2:0);
            for(var foe:around(p,e.getEyePos(),7)){
                if(foe==e)continue;
                line(world,2,e.getEyePos(),foe.getEyePos());
                foe.damage(p.getDamageSources().indirectMagic(p,p),Math.min(10,damage*.6f));
                if(--left<=0)break;
            }
        }
    }
}
