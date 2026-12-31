package taiga.mixin;
import taiga.NorthernUI;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityModel.class)
abstract class BodyPose {
    @Inject(method="method_17087(Lnet/minecraft/class_1309;FFFFF)V",at=@At("TAIL"),remap=false)
    private void northPose(LivingEntity e,float angle,float speed,float age,float yaw,float pitch,CallbackInfo ci){
        if(e!=MinecraftClient.getInstance().player)return;
        var model=(PlayerEntityModel<?>)(Object)this;
        boolean right=e.getMainArm()==Arm.RIGHT;
        var arm=right?model.rightArm:model.leftArm;
        float f=NorthernUI.pose(age-e.age);
        if(f<=0)return;
        arm.pitch+=(-1.6f+pitch*.012f-arm.pitch)*f-.33f*NorthernUI.kick;
        arm.roll+=(right?1:-1)*NorthernUI.tilt()*.02f*f;
        (right?model.rightSleeve:model.leftSleeve).copyTransform(arm);
    }
}
