package taiga;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.*;
import net.minecraft.client.model.*;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.*;
import net.minecraft.client.render.entity.feature.*;
import net.minecraft.client.render.entity.model.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.*;
import net.minecraft.util.Identifier;
@SuppressWarnings({"unchecked","rawtypes"})
public class Looks extends FeatureRenderer<LivingEntity,BipedEntityModel<LivingEntity>> {
 final ModelPart[] parts=new ModelPart[5];
 static void init(){
  LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type,renderer,helper,context)->{
   if((type==EntityType.PLAYER||type==EntityType.HUSK)&&renderer.getModel() instanceof BipedEntityModel)helper.register(new Looks((FeatureRendererContext)renderer));
  });
 }
 static void box(ModelPartData base,String key,int tone,float x,float y,float z,float w,float h,float depth,float tilt){
  base.addChild(key,ModelPartBuilder.create().uv(tone%2*32,tone/2*16).cuboid(-w/2,-h/2,-depth/2,w,h,depth),ModelTransform.of(x,y,z,0,0,tilt));
 }
 Looks(FeatureRendererContext ctx){
  super(ctx);
  for(int n=0;n<5;n++){
   ModelData data=new ModelData();var r=data.getRoot();
   if(n==0||n==2){
    box(r,"circlet",n==0?0:3,0,-6,-4.65f,9,.85f,.55f,0);
    box(r,"stone",n==0?2:4,0,-6,-5,1.3f,1.3f,.6f,.785f);
   }
   for(int a:new int[]{-1,1}){
    if(n==0||n==2)box(r,"band"+a,0,4.52f*a,-6,0,.4f,.7f,8.9f,0);
    if(n==1||n==4){
     box(r,"jaw"+a,5,2.1f*a,-.8f,-4.65f,2,1.25f,1.2f,0);
     box(r,"fang"+a,1,2.35f*a,-2,-5.05f,.85f,2.3f,.84f,.2f*a);
     box(r,"tip"+a,1,2.62f*a,-3.35f,-5.05f,.46f,.7f,.55f,.2f*a);
     box(r,"brow"+a,5,2.2f*a,-4.9f,-4.65f,3.8f,.9f,.75f,-.23f*a);
    }
    if(n==2||n==1||n==4){
     box(r,"ear"+a,n==2?6:5,5*a,-3.8f,0,2.1f,2.35f,1.1f,-.55f*a);
     box(r,"point"+a,n==2?6:5,6.35f*a,-4.95f,0,1.85f,1.05f,.75f,-.68f*a);
     box(r,"ring"+a,0,5.25f*a,-2.8f,-.2f,.58f,1.22f,1,0);
    }
    if(n==3||n==4){
     box(r,"beard"+a,7,2.35f*a,0,-4.6f,2.55f,4.2f,1.4f,.13f*a);
     box(r,"braid"+a,7,2.1f*a,2.55f,-4.65f,1.55f,2.45f,1.2f,0);
     box(r,"cuff"+a,0,2.1f*a,2.75f,-4.65f,1.75f,.85f,1.4f,0);
    }
   }
   if(n==3||n==4){
    box(r,"chin",7,0,1.9f,-4.8f,2.5f,5.25f,1.6f,0);
    box(r,"knot",0,0,3.95f,-4.9f,2.6f,1.1f,1.7f,0);
    box(r,"moustache",7,0,-1.7f,-5.1f,6,.86f,1.1f,0);
   }
   parts[n]=TexturedModelData.of(data,64,64).createModel();
  }
 }
 public void render(MatrixStack m,VertexConsumerProvider v,int light,LivingEntity e,float f,float g,float h,float i,float j,float k){
  if(e.isInvisible())return;
  int n=-1;
  if(e==MinecraftClient.getInstance().player)n=Guide.view.race;
  else if(e.getType()==EntityType.HUSK&&e.hasCustomName()){
   String t=e.getName().getString();if(t.startsWith("Орк")||t.startsWith("Гоблин"))n=1;if(t.startsWith("Тролль"))n=4;
  }
  if(n<0||n>=5)return;
  m.push();getContextModel().head.rotate(m);
  parts[n].render(m,v.getBuffer(RenderLayer.getEntityCutoutNoCull(Identifier.of("taiga","textures/folk.png"))),light,OverlayTexture.DEFAULT_UV);
  m.pop();
 }
}
