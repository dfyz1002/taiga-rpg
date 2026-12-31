package taiga.mixin;

import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import taiga.NorthernUI;

@Mixin(Camera.class)
abstract class CameraPose {
    @Inject(method="method_19321",at=@At("TAIL"),remap=false)
    private void northRecoil(CallbackInfo ci){
        if(!NorthernUI.shake||NorthernUI.kick<=0)return;
        Camera c=(Camera)(Object)this;
        c.getRotation().rotateX(.018f*NorthernUI.kick*(float)Math.sin(NorthernUI.kick*7));
    }
}
