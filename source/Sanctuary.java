package taiga;

import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import java.util.*;
import static taiga.North.*;
import static taiga.Guide.*;

final class Sanctuary {
    static final Map<UUID,Vec3d> warnings=new HashMap<>();
    static int sequence,deadline;
    static BlockPos altar;
    static void reset(){warnings.clear();sequence=deadline=0;altar=null;}
    static int scroll(ItemStack item){
        if(!item.isOf(Items.PAPER))return -1;
        var tag=item.get(DataComponentTypes.CUSTOM_DATA);
        if(tag==null)return -1;
        int n=tag.copyNbt().getInt("north_spell");
        return n>0&&n<book.length?n:-1;
    }
    static void ritual(ServerPlayerEntity p,int school){
        BlockPos b=p.getBlockPos().down();
        if(!world.getBlockState(b).isOf(Blocks.LODESTONE)||!world.getBlockState(b.down()).isOf(Blocks.MOSSY_STONE_BRICKS))return;
        if(!b.equals(altar)||time>deadline)sequence=0;
        altar=b;deadline=time+300;
        if(school==new int[]{6,1,2}[sequence])sequence++;
        else sequence=school==6?1:0;
        if(sequence==3){
            sequence=0;
            if(s.claimed.add("RUNE_ALTAR")){
                s.points+=2;s.known[13]=true;dirty=true;
                note(p,"Руна пробуждена • Грозовой удар и 2 очка");
                ring(world,2,p.getEyePos(),2,32);
            }
        }else note(p,"Алтарь  •  "+sequence+"/3  •  Дождь, снег, гроза");
    }
    static void tick(ServerPlayerEntity p){
        if(time%5!=0)return;
        if(time%200==0)warnings.entrySet().removeIf(t->world.getEntity(t.getKey())==null);
        for(var e:world.getEntitiesByClass(HuskEntity.class,p.getBoundingBox().expand(24),x->x.isAlive()&&x.canSee(p)&&!x.isTeammate(p))){
            var tags=e.getCommandTags();
            int k=tags.contains("north_boss_0")?0:tags.contains("north_boss_2")?1:tags.contains("north_boss_4")?4:-1;
            if(k<0||p.isCreative())continue;
            int phase=(time/5+Math.floorMod(e.getId(),20))%20;
            if(phase==0)warnings.put(e.getUuid(),p.getPos());
            var a=warnings.get(e.getUuid());
            if(a==null)continue;
            double radius=k==0?3:k==1?4:2;
            if(phase<6){
                ring(world,k,a.add(0,.15,0),radius,18);
                line(world,k,e.getEyePos(),e.getEyePos().add(0,1.3,0));
            }else{
                warnings.remove(e.getUuid());
                if(phase!=6)continue;
                line(world,k,e.getEyePos(),a.add(0,1,0));
                if(p.squaredDistanceTo(a)>radius*radius||!clear(p,e.getEyePos(),p.getEyePos()))continue;
                if(!p.damage(p.getDamageSources().indirectMagic(e,e),k==0?6:4))continue;
                if(k==0)p.setOnFireFor(2);
                if(k==1)p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,40,2));
                if(k==4){e.heal(4);p.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS,65,0));}
            }
        }
    }
}
