package taiga;

import net.fabricmc.api.ModInitializer;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.util.Identifier;

public final class Staffs implements ModInitializer {
    static final Item[] rods = new Item[27];
    public void onInitialize(){
        for(int i=0;i<rods.length;i++){
            rods[i]=Registry.register(Registries.ITEM,Identifier.of("taiga","staff_"+i/3+"_"+i%3),
                new Item(new Item.Settings().maxCount(1)){
                    @Override public boolean hasGlint(ItemStack stack){
                        return NorthernUI.glow && NorthernUI.raise>.4f || super.hasGlint(stack);
                    }
                });
        }
    }
    static int held(ItemStack stack){
        for(int i=0;i<rods.length;i++) if(stack.isOf(rods[i]))return i;
        return -1;
    }
}
