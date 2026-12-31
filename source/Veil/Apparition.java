package veil;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.*;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import java.util.*;

public class Apparition implements ClientModInitializer {
 public void onInitializeClient(){
  EntityRendererRegistry.register(Hunt.HART,c->new Shape(c,true));
  EntityRendererRegistry.register(Hunt.WEAVER,c->new Shape(c,false));
 }
 static class Shape extends EntityRenderer<Hunt.Stalker>{
  static final Identifier SKIN=Identifier.of("taiga_veil","textures/veil.png"),EYES=Identifier.of("taiga_veil","textures/glow.png");
  final boolean tall;
  final ModelPart root,body,head,jaw;
  final List<ModelPart> parts;
  int index;
  ModelPartData joint(ModelPartData base,String key,float x,float y,float z,float pitch,float yaw,float roll){
   return base.addChild(key,ModelPartBuilder.create(),ModelTransform.of(x,y,z,pitch,yaw,roll));
  }
  void box(ModelPartData base,int tone,float x,float y,float z,float w,float h,float d,float roll,float pitch){
   base.addChild("v"+index++,ModelPartBuilder.create().uv(tone%4*64,tone/4*64).cuboid(-w/2,-h/2,-d/2,w,h,d),ModelTransform.of(x,y,z,pitch,0,roll));
  }
  void bar(ModelPartData base,int tone,float x,float y,float z,float w,float h,float d){
   box(base,tone,x,y,z,w,h,d,0,0);
  }
  Shape(EntityRendererFactory.Context context,boolean elongated){
   super(context);tall=elongated;shadowRadius=tall?.44f:.64f;
   ModelData data=new ModelData();var r=data.getRoot();
   var torso=joint(r,"body",0,tall?-22:-11,0,0,0,0);
   if(tall){
    bar(torso,0,0,-1,0,7,5,6);
    box(torso,1,0,-7,0,4,11,4,0,.13f);
    box(torso,0,0,-11,-1,11,7,7,0,.14f);
    bar(torso,5,0,-10,-4.65f,2.1f,6,.65f);
    for(int i=0;i<8;i++)bar(torso,3,0,-1.7f*i,3.3f-i*.11f,1.8f,1.15f,1.9f);
    for(int side:new int[]{-1,1}){
     for(int i=0;i<5;i++){
      float width=5.8f-i*.58f;
      box(torso,i%2==0?10:2,side*(width*.5f+.45f),-13+i*1.52f,-4.4f+i*.21f,width,.82f,1.1f,-side*.29f,.07f);
      bar(torso,3,side*width,-13.6f+i*1.52f,-.5f,1.1f,.88f,7.2f);
     }
     box(torso,4,side*6.2f,-13,0,5,4,8,-side*.28f,.3f);
     for(int j=0;j<4;j++)box(torso,4,side*(4.7f+j*.97f),-8.6f+j*.92f,3,1.9f,12+j*1.8f,1.1f,-side*.14f,.18f);
     var leg=joint(r,"leg"+side,side*2.7f,-21.5f,0,0,0,0);
     box(leg,1,0,5.3f,-1,3.5f,11.3f,3.8f,0,-.18f);
     var knee=joint(leg,"knee",0,10.6f,-2,.25f,0,0);
     bar(knee,0,0,4.6f,0,2.4f,10,2.45f);
     bar(knee,3,0,.2f,-1,2.9f,2.2f,2.5f);
     bar(knee,0,0,10,-1,3.3f,2.9f,5.3f);
     for(int j=-1;j<=1;j++)bar(knee,2,j,10.8f,-3.3f,.77f,1.2f,2);
     var arm=joint(torso,"arm"+side,side*7,-12.3f,-1,0,0,-side*.34f);
     bar(arm,3,0,6,0,3.1f,13,3.3f);
     var elbow=joint(arm,"elbow",0,12.5f,0,-.51f,0,side*.57f);
     for(int j:new int[]{-1,1})bar(elbow,j==1?10:6,j*.95f,6.6f,0,1.1f,14,2);
     var hand=joint(elbow,"hand",0,13,0,0,0,0);
     bar(hand,0,0,.9f,0,4,3.6f,2.4f);
     for(int j=0;j<4;j++){
      float len=5.1f+(j==1?2:0)+(j==2?1:0);
      box(hand,3,j-1.6f,2+len*.5f,0,.8f,len,1,(1.6f-j)*.12f,-.1f);
      box(hand,2,(j-1.6f)*1.45f,2.2f+len,-1,.59f,4.1f,.62f,0,-.85f);
     }
    }
   }else{
    box(torso,0,0,-1,3,12,10,17,0,-.23f);
    box(torso,4,0,-3.6f,7,10,9,10,0,-.22f);
    for(int j=0;j<5;j++)box(torso,3,0,-5-j*.5f,j*3-3,10-j*.6f,1.7f,1.65f,0,-.3f);
    for(int side:new int[]{-1,1})for(int i=0;i<4;i++){
     var hip=joint(torso,"hip"+side+"_"+i,side*4,0,-5+i*4.4f,0,side*(.85f-i*.57f),-side*(i==0?.97f:.52f+i*.055f));
     bar(hip,3,side*7.5f,0,0,15.8f,2.25f,2.25f);
     bar(hip,2,side*15,0,0,2.8f,2.85f,2.7f);
     var shin=joint(hip,"shin",side*15,0,0,0,0,side*(i==0?1.32f:.4f));
     float span=i==0?22:18+i*.5f;
     bar(shin,1,0,span/2,0,1.7f,span,1.8f);
     for(int q=0;q<3;q++)box(shin,3,side*1.1f,3.8f+q*3,0,.8f,4.2f,1,side*.66f,0);
     box(hip,10,side*15,-2,0,1.1f,6.6f,1.2f,side*.45f,0);
     bar(shin,3,0,2,0,2.1f,1.7f,2.2f);
     box(shin,2,-side*.8f,span+1,0,1.1f,4.3f,1.3f,side*.43f,0);
    }
   }
   var face=joint(torso,"face",0,tall?-16:-1,tall?-3:-6,0,0,0);
   var chin=joint(face,"jaw",0,tall?1.3f:1,-1,0,0,0);
   if(tall){
    // Long split mask over a recessed face. The two sides of the crown grew unevenly.
    box(face,4,0,-2,-1,8,8,7,0,-.17f);
    box(face,10,0,-4,-3.5f,8.5f,4.7f,4,0,-.18f);
    bar(face,0,0,-1,-5.5f,8,4,1.3f);
    bar(face,2,0,-1,-6.3f,1.3f,5,1.2f);
    box(face,10,0,.4f,-7,3.8f,3,3,0,-.28f);
    bar(face,0,0,.7f,-8.6f,1.6f,2,.55f);
    bar(face,7,0,2,-4.2f,4,5,3);
    bar(chin,5,0,2,-3.8f,4,3.7f,3);
    bar(chin,3,0,3.6f,-6,4.6f,1.1f,2);
    for(int k:new int[]{-1,1}){
     bar(face,9,k*2.15f,-1.85f,-6.25f,.53f,.7f,.45f);
     box(face,2,k*2.5f,-3.6f,-6,4.3f,1.3f,1.65f,-k*.21f,0);
     box(face,10,k*3.65f,-.45f,-5.65f,1.2f,4,1.7f,k*.29f,.22f);
     box(face,2,k*2.45f,.73f,-7,1.65f,1.55f,2.4f,k*.25f,0);
     box(chin,10,k*2.47f,1.6f,-3.6f,1.1f,1.6f,7,k*.16f,.48f);
     for(int j=0;j<4;j++){
      float x=k*(.4f+.77f*j);
      box(face,2,x,2.17f,-8.03f+j*.14f,.54f,j==2?3.5f:1.75f,.63f,k*(j-1)*.09f,.14f);
      box(chin,2,x*.81f,2.42f,-6.5f,.5f,j==3?3:1.8f,.55f,-k*.11f,-.07f);
     }
     var ant=joint(face,"antler"+k,k*3,-5,-1,-.28f,k*.2f,k*(k>0?1.12f:.91f));
     bar(ant,3,0,-5,0,2.15f,11.5f,2.3f);
     var fork=joint(ant,"branch",0,-10,0,.2f,0,-k*.77f);
     bar(fork,10,0,-4,0,1.45f,9,1.6f);
     box(fork,2,-k*1.1f,-9,0,.74f,k>0?5:7,.88f,-k*.48f,0);
     box(fork,3,k*2.8f,-5,0,1.1f,9,1.15f,k*.8f,0);
     for(int i=0;i<3;i++){
      float len=5+i*1.9f+(i==0&&k<0?3:0);
      box(ant,i==1?3:10,-k*len*.37f,-3-i*3.25f,0,1.15f,len,1.15f,-k*.97f,.08f);
     }
     for(int i=0;i<6;i++){
      float len=7+(i*7+(k+1)*2)%11;
      box(face,i%3==0?6:0,k*(4.1f+i*.54f),-4+len*.5f,-2+i*.65f,.7f,len,.85f,-k*.11f,.07f);
     }
     for(int i=0;i<4;i++){
      float len=5+(i*5)%8;
      box(torso,3,k*(5+i*1.5f),-14-i*.4f,1.5f,1.15f,len,1.22f,k*(.35f+.19f*i),-.42f);
     }
     for(int i=0;i<6;i++){
      float len=6+(i*7+k+1)%10;
      box(torso,i%2==0?6:4,k*(.77f+i*.72f),len*.5f,-1.85f+i*.45f,.9f,len,1,-k*.14f,.08f);
     }
    }
   }else{
    // A hollow throat encircled by hooked teeth and two pairs of grasping palps.
    bar(face,4,0,-1,-2,11,9,7);
    bar(face,7,0,1,-5.65f,9,8,2);
    bar(face,0,0,1,-6.8f,6.9f,6.5f,.5f);
    bar(chin,7,0,2.3f,-3,8,4,5);
    bar(chin,5,0,3.5f,-5.4f,7,1.5f,1.4f);
    for(int k:new int[]{-1,1}){
     box(face,10,k*3,-4.6f,-4,6,3,4,k*.2f,0);
     for(int j=0;j<4;j++){
      float x=k*(1.16f+j*1.27f),y=-4.5f+j*j*.27f;
      bar(face,0,x,y,-6.1f,1.8f,2.2f,1.3f);
      bar(face,8,x,y,-6.87f,j==0?1:.64f,j==0?1.3f:.65f,.42f);
     }
     box(face,3,k*4.85f,.55f,-5.7f,1.6f,5.6f,2,-k*.12f,0);
     box(face,5,k*3.35f,-2.36f,-6.9f,2.2f,1,1,k*.28f,0);
     for(int j=0;j<5;j++){
      float x=k*(.38f+.78f*j);
      box(face,2,x,-1.55f+j*.18f,-7.6f,.49f,1.8f+(j%2)*1.25f,.8f,-k*.22f,.13f);
      box(chin,2,x,2.33f,-6,.43f,2.6f-(j%2)*1.1f,.7f,k*.24f,-.19f);
     }
     for(int j=0;j<3;j++)box(face,10,k*3.83f,.13f+j*1.35f,-7,2.2f,.55f,.83f,k*.34f,0);
     box(face,1,k*6.5f,-1,-6,2.5f,6.5f,2.5f,k*.39f,.48f);
     box(face,10,k*6.62f,3,-8.1f,1.38f,5.6f,1.6f,k*.44f,-.35f);
     box(face,2,k*4.62f,5.8f,-8.8f,.76f,3.6f,.85f,k*1.01f,-.12f);
     box(chin,3,k*4.6f,2,-4,1.4f,7,1.5f,-k*.49f,-.63f);
     box(chin,2,k*5.2f,5.7f,-7,1,4,1,k*.63f,-.51f);
     for(int j=0;j<5;j++)box(torso,3,k*(3.3f+j*.33f),-6.1f-j*.44f,j*3-2,1.14f,7+j%3,1.5f,k*.53f,-.6f);
    }
   }
   root=TexturedModelData.of(data,256,256).createModel();body=root.getChild("body");head=body.getChild("face");jaw=head.getChild("jaw");parts=root.traverse().toList();
  }
  public Identifier getTexture(Hunt.Stalker entity){return SKIN;}
  static float sin(float v){return MathHelper.sin(v);}
  public void render(Hunt.Stalker e,float yaw,float dt,MatrixStack m,VertexConsumerProvider vertices,int light){
   parts.forEach(ModelPart::resetTransform);
   float t=e.age+dt,breath=sin(t*.119f),walk=MathHelper.clamp(e.limbAnimator.getSpeed(dt)*1.8f,0,1);
   float phase=e.limbAnimator.getPos(dt)*(tall?.58f:1.04f);
   float cycle=e.swing<=0?0:1-(e.swing-dt)/(tall?22f:16f);
   float wind=sin(Math.min(1,cycle*1.5f)*3.14159f);
   float snap=Math.max(0,1-Math.abs(cycle-(tall?.73f:.625f))*4.2f);
   float dig=e.claw>0?sin((12-e.claw+dt)*.27f):0;
   float hurt=e.hitFlash>0?sin((10-e.hitFlash+dt)*.31f):0;
   float twitch=(float)Math.pow(Math.max(0,sin(t*.083f)),18)*sin(t*1.44f);
   float born=MathHelper.clamp(t/22,0,1);float death=MathHelper.clamp((e.deathTime+dt)/20f,0,1);
   body.pivotY+=breath*.38f+walk*Math.abs(sin(phase))*.9f;
   body.pitch=.035f*breath-wind*.24f+snap*.47f-hurt*.35f;
   body.pivotZ-=snap*4+dig*1.5f;
   head.roll=.12f*sin(t*.087f)+twitch*.54f+hurt*.46f;
   head.pitch=.05f*breath+e.getPitch()*.011f+snap*.2f-wind*.31f;
   head.yaw=.12f*sin(t*.055f)+twitch*.21f;
   jaw.pitch=.38f+.11f*breath+.94f*wind+.52f*dig+.31f*hurt+.12f*twitch;
   if(tall){
    body.roll=.055f*walk*sin(phase);body.yaw=.105f*walk*sin(phase);
    for(int side:new int[]{-1,1}){
     float stride=side*sin(phase)*walk;
     var leg=root.getChild("leg"+side);leg.pitch=.46f*stride;
     leg.getChild("knee").pitch+=.58f*Math.max(0,side*sin(phase+1.57f))*walk;
     var arm=body.getChild("arm"+side);
     arm.pitch=-stride*.43f+.085f*breath-2.44f*wind-.85f*snap-1.1f*dig;
     arm.roll+=side*(-.32f*wind+.06f*breath);
     var elbow=arm.getChild("elbow");elbow.pitch+=-.22f*walk-.39f*wind-.33f*dig;
     elbow.getChild("hand").pitch=-.19f+.27f*sin(t*.15f+side)+snap;
    }
   }else{
    body.pivotY-=wind*2;body.pivotZ-=snap*3;
    for(int side:new int[]{-1,1})for(int j=0;j<4;j++){
     var hip=body.getChild("hip"+side+"_"+j);
     float a=phase+3.14159f*j+(side>0?0:3.14159f);
     float lift=Math.max(0,sin(a))*walk;
     hip.yaw+=side*.41f*sin(a+1.57f)*walk;
     hip.roll-=side*(.22f*lift+.04f*breath+(j==0?.64f*(wind+dig):0));
     hip.getChild("shin").roll+=side*.39f*lift;
    }
   }
   m.push();m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180-yaw));m.scale(-1,-1,1);
   m.scale(1-death*.65f,Math.max(.035f,born*(1-death*.94f)),1-death*.65f);
   root.render(m,vertices.getBuffer(RenderLayer.getEntityCutoutNoCull(SKIN)),light,OverlayTexture.DEFAULT_UV);
   root.render(m,vertices.getBuffer(RenderLayer.getEyes(EYES)),15728880,OverlayTexture.DEFAULT_UV);
   m.pop();
  }
 }
}
