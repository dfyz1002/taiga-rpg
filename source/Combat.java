package taiga;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.*;
import net.minecraft.entity.attribute.*;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.projectile.*;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import static taiga.Guide.*;
import static taiga.North.*;

final class Combat {
    static int heavy,guard,guardCd,counter,skill,ward,imbue=-1,shield;
    static void clear(){heavy=guard=guardCd=counter=skill=ward=shield=0;imbue=-1;}
    static void init(){
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim,source,amount)->{
            if(world==null||victim.getWorld()!=world||s==null||last!=world.getServer())return true;
            if(source.getSource() instanceof ArrowEntity arrow&&arrow.getCommandTags().contains("north_imbued")
                &&source.getAttacker() instanceof ServerPlayerEntity shooter){
                if(!enemy(shooter,victim))return false;
                victim.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,60,1));
            }
            if(victim instanceof ServerPlayerEntity p&&last.isHost(p.getGameProfile())){
                if(source.getAttacker() instanceof LivingEntity a&&enemy(p,a)){
                    if(guard>0){
                        guard=0;counter=34;
                        if(source.getSource() instanceof ProjectileEntity shot&&s.job==1&&p.isBlocking()){
                            // Consume the original instead of redirecting a projectile into bystanders.
                            shot.discard();
                            line(world,2,p.getEyePos(),a.getEyePos());
                            a.damage(p.getDamageSources().indirectMagic(p,p),Math.min(12,amount));
                        }
                        note(p,"Парирование • тяжёлый удар без зарядки");
                        return false;
                    }
                    if(shield>0){shield=0;return false;}
                }
            }
            return true;
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e,w)->{
            if(w==world&&e instanceof ArrowEntity arrow&&arrow.getOwner() instanceof ServerPlayerEntity p
                &&last!=null&&last.isHost(p.getGameProfile())&&s!=null&&arrow.addCommandTag("north_shot")){
                if(s.job==2)arrow.setDamage(arrow.getDamage()+.8);
                if(s.spec(2,0))arrow.setVelocity(arrow.getVelocity().multiply(1.45));
                if(imbue>=0){
                    arrow.setDamage(arrow.getDamage()+2);
                    arrow.addCommandTag("north_imbued");
                    spark(w,book[imbue].school(),arrow.getPos(),10);imbue=-1;
                }
            }
        });
    }
    static void upgrade(ServerPlayerEntity p,int i){
        if(!p.isAlive()||p.isSpectator())return;
        if(i>=100&&i<108&&s.job<0){
            s.job=i-100;dirty=true;
        }else if(i==99&&s.job>=0){
            if(!p.isCreative()&&p.experienceLevel<5){note(p,"Для сброса нужно 5 уровней");return;}
            if(!p.isCreative())p.addExperienceLevels(-5);
            s.points+=Integer.bitCount(s.talents);s.talents=0;s.job=-1;imbue=-1;dirty=true;
        }else if(s.available(i)){
            if(s.points>0)s.points--;
            else if(p.experienceLevel>=3||p.isCreative()){if(!p.isCreative())p.addExperienceLevels(-3);}
            else {note(p,"Нужно 1 очко или 3 уровня");return;}
            s.talents|=1<<i;dirty=true;
        }
    }
    static boolean behind(ServerPlayerEntity p,LivingEntity target){
        var dest=target.getPos().subtract(target.getRotationVec(1).multiply(1.7,0,1.7));
        BlockPos b=BlockPos.ofFloored(dest);
        if(!world.getWorldBorder().contains(b)||!world.isSpaceEmpty(p,p.getBoundingBox().offset(dest.subtract(p.getPos())))
            ||!world.getBlockState(b.down()).isSolidBlock(world,b.down())||!North.clear(p,p.getEyePos(),dest.add(0,1,0)))return false;
        p.requestTeleport(dest.x,dest.y,dest.z);
        p.lookAt(net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor.EYES,target.getEyePos());
        return true;
    }
    static void health(ServerPlayerEntity p){
        var hp=p.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        var key=Identifier.of("taiga","glass");
        if(hp==null)return;
        if(s.has(2)&&!hp.hasModifier(key)){
            hp.addTemporaryModifier(new EntityAttributeModifier(key,-.3,EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            p.setHealth(Math.min(p.getHealth(),p.getMaxHealth()));
        }
        if(!s.has(2)&&hp.hasModifier(key))hp.removeModifier(key);
    }
    static void tick(ServerPlayerEntity p,int keys){
        if(guard>0)guard--;if(counter>0)counter--;if(guardCd>0)guardCd--;
        if(skill>0)skill--;if(ward>0)ward--;if(shield>0)shield--;
        if(s.ultimate>0)s.ultimate--;if(s.dodge>0)s.dodge--;if(s.combat>0)s.combat--;
        if(time%10==0){
            health(p);
            if(s.has(7)&&ward==0&&p.getHealth()<=6){
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION,120,1));ward=600;
            }
            if(s.job==1&&p.getHealth()<p.getMaxHealth()*.5)p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH,22,0));
            if(s.job==3&&p.isBlocking()&&time%60==0)p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION,60,0));
            if(s.job==5&&p.isSneaking())p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED,20,1));
            if(s.job==4&&p.getWorld().getBlockState(p.getBlockPos().down()).isOf(net.minecraft.block.Blocks.GRASS_BLOCK)&&time%60==0)p.heal(1);
            if(s.job==6&&s.staff>=0)s.mana=Math.min(s.capacity(),s.mana+2);
            if(s.job==7&&p.getHealth()<=8)s.mana=Math.min(s.capacity(),s.mana+3);
            if(s.spec(4,1)||s.spec(2,1))pets(p,false);
            if(s.has(10)||s.has(11))spark(world,s.job%7,p.getPos().add(Math.sin(time*.1),.6,Math.cos(time*.1)),1);
        }
        if((keys&128)!=0)heavy=0;
        if((keys&4)!=0&&s.combat==0)heavy=Math.min(24,heavy+1);
        else if(heavy>0){strike(p);heavy=0;}
        if((keys&8)!=0&&s.dodge==0&&p.isOnGround()){
            var direction=p.getRotationVec(1).multiply(1,0,1).normalize();
            p.setVelocity(direction.multiply(p.isSneaking()?-.88:.88).add(0,.19,0));
            p.velocityModified=true;s.dodge=s.has(1)?22:38;
            ring(world,1,p.getPos(),.6,10);
        }
        if((keys&16)!=0&&guardCd==0){guard=s.spec(1,1)?12:6;guardCd=36;ring(world,5,p.getPos().add(0,1,0),1,14);}
        if((keys&32)!=0&&skill==0)ability(p,false);
        if((keys&64)!=0&&s.ultimate==0)ability(p,true);
        s.blessing=skill;
        s.condition=guard>0?"Парирование":counter>0?"Контратака":heavy>0?"Замах "+heavy*100/24+"%":shield>0?"Оберег":imbue>=0?"Руна: "+schools[book[imbue].school()]:"";
    }
    static void strike(ServerPlayerEntity p){
        String weapon=id(p.getMainHandStack());
        boolean reach=weapon.contains("spear")||weapon.contains("glaive")||weapon.contains("pike");
        boolean crush=weapon.contains("hammer")||weapon.contains("mace")||weapon.endsWith("_axe");
        boolean fast=weapon.contains("dagger")||weapon.contains("knife");
        var target=aim(p,reach?6:4);
        if(target==null)return;
        p.swingHand(Hand.MAIN_HAND,true);
        double scale=counter>0?2.4:.6+heavy/20.0;
        if(s.spec(1,0)&&p.getHealth()<10)scale+=.8;
        if(s.spec(5,0)&&p.isSneaking())scale+=1;
        if(s.spec(3,1)&&target.getType().isIn(net.minecraft.registry.tag.EntityTypeTags.UNDEAD))scale+=.8;
        int rune=imbue;
        if(rune<0&&s.job==3)rune=3;
        float damage=(float)Math.min(32,p.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE)*scale+(rune>=0?4:0));
        if(crush||counter>0||s.spec(6,1))target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,22,6));
        if(rune>=0){hit(p,target,rune,damage,heavy>=16);imbue=-1;}
        else {
            var mark=marks.get(target.getUuid());
            if(mark!=null&&mark.element()==1&&mark.until()>time&&heavy>=16)hit(p,target,1,damage,true);
            else target.damage(p.getDamageSources().playerAttack(p),damage);
        }
        if(s.spec(6,1))for(var e:around(p,target.getEyePos(),4))if(e!=target)hit(p,e,2,4,false);
        if(s.spec(3,0))p.heal(2);
        s.combat=fast?9:crush?26:18;counter=0;
    }
    static void pets(ServerPlayerEntity p,boolean heal){
        for(var e:world.getEntitiesByClass(TameableEntity.class,p.getBoundingBox().expand(12),a->a.isOwner(p))){
            if(heal)e.heal(8);
            else e.addStatusEffect(new StatusEffectInstance(s.job==4?StatusEffects.STRENGTH:StatusEffects.RESISTANCE,40,0));
        }
    }
    static void ability(ServerPlayerEntity p,boolean ult){
        int job=s.job;
        if(job<0){note(p,"Выбери класс в созвездиях");return;}
        boolean alt=p.isSneaking()&&!ult;
        int node=ult?12:alt?9:8;
        if(!s.has(node)){note(p,"Сначала открой звезду приёма");return;}
        int cost=ult?50:20;
        if(s.mana<cost){note(p,"Нужно маны: "+cost);return;}
        int spell=new int[]{12,10,1,22,15,20,2,18}[job];
        var target=aim(p,24);
        if(job==5&&!alt&&!ult&&(target==null||!behind(p,target))){note(p,"Нужна цель со свободным местом за спиной");return;}
        s.mana-=cost;
        if(ult)s.ultimate=600;else skill=100;
        Vec3d center=p.getPos().add(0,1,0);
        ring(world,book[spell].school(),center,ult?4:1.6,ult?32:16);
        sound(p,spell,center,.8f);
        if(alt){
            switch(job){
                case 0 -> {s.cd=0;s.mana=Math.min(s.capacity(),s.mana+45);}
                case 1 -> {shield=80;counter=40;}
                case 2 -> {imbue=1;p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED,120,1));}
                case 3 -> {p.heal(7);p.removeStatusEffect(StatusEffects.POISON);}
                case 4 -> {pets(p,true);p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION,120,1));}
                case 5 -> p.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY,90,0));
                case 6 -> {imbue=s.active;shield=60;}
                case 7 -> {p.heal(4);p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH,100,0));}
            }
            return;
        }
        if(ult)switch(job){
            case 0 -> {s.cd=0;s.mana=s.capacity();}
            case 1 -> p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH,180,2));
            case 2 -> {pets(p,true);imbue=12;}
            case 3 -> {shield=180;p.heal(12);}
            case 4 -> {pets(p,true);p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION,200,2));}
            case 5 -> {s.dodge=0;p.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY,150,0));}
            case 6 -> {imbue=12;p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE,160,1));}
            case 7 -> p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION,200,2));
        }
        if(!ult&&job==1)counter=40;
        if(!ult&&job==3)shield=70;
        if(!ult&&job==6)imbue=2;
        if((job==0||job==2||job==6)&&target!=null)center=target.getEyePos();
        for(var e:around(p,center,ult?9:job==2?5:4)){
            line(world,book[spell].school(),p.getEyePos(),e.getEyePos());
            hit(p,e,spell,ult?19:job==5?14:7,ult);
        }
    }
}
