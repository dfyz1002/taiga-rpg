package taiga.mixin;
import taiga.NorthernUI;

import net.minecraft.client.render.*;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
abstract class HandPose {
    // The pack is remapped with TinyRemapper, so injection names are intermediary.
    @Inject(method="method_3228",at=@At("HEAD"),remap=false)
    private void northBegin(AbstractClientPlayerEntity p,float dt,float pitch,Hand hand,float swing,
        ItemStack stack,float equip,MatrixStack m,VertexConsumerProvider vertices,int light,CallbackInfo ci){
        m.push();
        if(hand!=Hand.MAIN_HAND)return;
        float f=NorthernUI.pose(dt),kick=NorthernUI.kick;
        if(f==0&&kick==0)return;
        float sign=p.getMainArm()==Arm.RIGHT?1:-1;
        m.translate(-sign*.12*f,.15*f,.18*kick);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(19*f-12*kick));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(sign*(NorthernUI.tilt()*f-8*kick)));
    }
    @Inject(method="method_3228",at=@At("RETURN"),remap=false)
    private void northEnd(AbstractClientPlayerEntity p,float dt,float pitch,Hand hand,float swing,
        ItemStack stack,float equip,MatrixStack m,VertexConsumerProvider vertices,int light,CallbackInfo ci){
        m.pop();
    }
}
