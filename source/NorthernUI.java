package taiga;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.*;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import java.nio.file.*;
import static taiga.Guide.*;
import static taiga.North.book;

public class NorthernUI {
    static final int gold=0xffedc580,white=0xffecf9ff,blue=0xff86ddec;
    static final int[] tint={0xffff8959,0xff85eaff,0xffffda68,0xff91efa2,0xffc193ff,0xfffff2bf,0xff68bcff};
    static KeyBinding sky,wheel,heavy,dash,parry,skill,fin;
    public static float kick;
    static float raise,previous;
    static int flash;
    static volatile int density=2;
    static boolean glow=true,blink=false;
    public static boolean shake=false;
    static Path prefs=Path.of("config","taiga-effects.txt");
    static KeyBinding bind(String name,int key){
        return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.taiga."+name,key,"category.taiga"));
    }
    static void init(){
        sky=bind("sky",75);wheel=bind("wheel",72);heavy=bind("heavy",82);
        dash=bind("dash",88);parry=bind("parry",67);skill=bind("skill",66);fin=bind("final",78);
        if(Files.exists(prefs))try{
            String[] options=Files.readString(prefs).trim().split(",");
            density=Math.clamp(Integer.parseInt(options[0]),0,2);
            glow=Boolean.parseBoolean(options[1]);blink=Boolean.parseBoolean(options[2]);shake=Boolean.parseBoolean(options[3]);
        }catch(Exception ignored){density=2;}
        HudRenderCallback.EVENT.register((d,t)->hud(d));
    }
    static void prefs(){
        try{Files.createDirectories(prefs.getParent());Files.writeString(prefs,density+","+glow+","+blink+","+shake);}
        catch(Exception ex){System.err.println("Taiga settings: "+ex);}
    }
    static void clear(){raise=previous=kick=0;flash=0;}
    public static float pose(float delta){return previous+(raise-previous)*Math.clamp(delta,0,1);}
    public static float tilt(){
        if(heavy.isPressed())return id(MinecraftClient.getInstance().player.getMainHandStack()).contains("axe")?-36:29;
        return new float[]{-12,9,-23,18,24,0,-6}[book[view.active].school()];
    }
    static void input(MinecraftClient c){
        if(c.currentScreen==null){
            if(sky.wasPressed())c.setScreen(new Sky());
            else if(wheel.wasPressed())c.setScreen(new Wheel());
        }
        int keys=128;
        if(c.currentScreen==null){
            keys=(cast.isPressed()?1:0)|(cast.wasPressed()?2:0)|(heavy.isPressed()?4:0)
                |(dash.wasPressed()?8:0)|(parry.wasPressed()?16:0)|(skill.wasPressed()?32:0)|(fin.wasPressed()?64:0);
        }
        run(c,6,keys);
        previous=raise;
        if((keys&2)!=0&&view.cd==0)flash=6;
        if((keys&16)!=0)flash=7;
        if((keys&5)!=0 || flash>0)raise=Math.min(1,raise+.21f);
        else raise=Math.max(0,raise-.12f);
        if(flash>0)flash--;
        if(view.cd>0 && lastCd==0)c.player.swingHand(net.minecraft.util.Hand.MAIN_HAND);
        kick=Math.max(0,kick-.15f);
        if(view.cd>0&&lastCd==0)kick=1;
        lastCd=view.cd;
        if(glow&&density>0&&raise>0&&c.player.age%6==0){
            var p=c.player;
            var at=p.getEyePos().add(p.getRotationVec(1).multiply(2.4)).add(0,.35,0);
            c.world.addParticle(North.colors[book[view.active].school()],at.x,at.y,at.z,0,.015,0);
        }
    }
    static int lastCd;
    static void hud(DrawContext d){
        var c=MinecraftClient.getInstance();
        if(c.player==null||c.getServer()==null||c.options.hudHidden||c.currentScreen!=null||c.player.isSpectator())return;
        var v=view;int col=tint[book[v.active].school()];
        int y=d.getScaledWindowHeight()-82;
        var font=c.textRenderer;
        if(v.charge>0&&glow)Sigil.draw(d,book[v.active].school(),v.charge,col,v.active==9&&c.options.getPerspective().isFirstPerson());
        if(blink&&kick>.65)d.fill(0,0,d.getScaledWindowWidth(),d.getScaledWindowHeight(),0x13000000|(col&0xffffff));
        d.fillGradient(6,y,146,y+32,0xd0152939,0xd007111e);d.drawBorder(6,y,140,32,0x998e805d);
        d.drawItem(new ItemStack(item(pages[0][v.active].icon())),10,y+6);
        d.drawTextWithShadow(font,font.trimToWidth(book[v.active].name(),110),29,y+4,col);
        d.fill(29,y+15,140,y+19,0xff203746);
        d.fillGradient(29,y+15,29+111*v.mana/v.capacity(),y+19,blue,0xff2174a8);
        d.drawTextWithShadow(font,v.mana+"/"+v.capacity()+"   "+(v.cd>0?String.format(java.util.Locale.ROOT,"%.1f с",v.cd/20f):"✦"),29,y+21,white);
        if(v.charge>0)d.fill(7,y+30,7+138*v.charge/100,y+32,gold);
        String label=v.condition+(v.blessing>0?"  ◆ "+(v.blessing+19)/20:"")+(v.ultimate>0?"  ★ "+(v.ultimate+19)/20:"");
        d.drawTextWithShadow(font,label,9,y-11,gold);
    }
    static class Wheel extends Screen {
        Wheel(){super(Text.literal("Избранное"));}
        public boolean shouldPause(){return false;}
        public void render(DrawContext d,int x,int y,float dt){
            d.fill(0,0,width,height,0x9906111d);
            int cx=width/2,cy=height/2;
            d.fill(cx-47,cy-11,cx+47,cy+11,0xee0d1926);
            d.drawBorder(cx-47,cy-11,94,22,0xffa99360);
            int focus=view.active;
            for(int j=0;j<8;j++){
                double a=j*Math.PI/4;
                int u=cx+(int)(70*Math.sin(a)),v=cy-(int)(70*Math.cos(a));
                int i=view.wheel[j];
                boolean selected=Math.hypot(u-x,v-y)<20;
                d.fill(u-16,v-16,u+16,v+16,selected?0xff285668:0xee101d2a);
                d.drawBorder(u-16,v-16,32,32,selected?gold:0xff528593);
                if(i<0){d.drawCenteredTextWithShadow(textRenderer,"+",u,v-4,0xff557486);continue;}
                d.drawItem(new ItemStack(item(pages[0][i].icon())),u-8,v-8);
                if(selected)focus=i;
            }
            d.drawCenteredTextWithShadow(textRenderer,textRenderer.trimToWidth(book[focus].name(),92),cx,cy-4,gold);
            d.drawCenteredTextWithShadow(textRenderer,"ПКМ в списке магии — добавить или убрать",cx,cy+96,white);
        }
        public boolean mouseClicked(double x,double y,int b){
            for(int j=0;j<8;j++){
                double a=j*Math.PI/4;
                if(Math.hypot(width/2+70*Math.sin(a)-x,height/2-70*Math.cos(a)-y)<20&&view.wheel[j]>=0){
                    run(client,0,view.wheel[j]);close();return true;
                }
            }
            return true;
        }
    }
    static final String[][] jobs={
        {"Маг","Повелитель стихий","Архимаг","Усиленные реакции и приток маны","Грозовой узел","Обновление маны","Сильнее огонь, лёд и молния","Дешевле заклинания","Полный запас и разряд"},
        {"Воин","Берсерк","Страж","Сила при ранах. Щит отражает выстрелы при парировании","Удар холода","Защита и контратака","Яростный удар при ранах","Длинное окно парирования","Боевой раж"},
        {"Следопыт","Снайпер","Хозяин леса","После магии следующая стрела замедляет врага","Залп инея","Бег и ледяная стрела","Стрелы летят быстрее","Защита питомцев","Залп и лечение зверей"},
        {"Паладин","Рыцарь света","Карающий клинок","Лечение при блоке. Тяжёлый удар несёт свет","Вспышка и оберег","Исцеление","Удары лечат","Крушит нежить","Святое убежище"},
        {"Друид","Хранитель природы","Повелитель зверей","Восстанавливает здоровье на траве","Корни","Лечение стаи","Природа даёт поглощение","Усиливает питомцев","Весеннее пробуждение"},
        {"Теневой клинок","Ассасин","Теневой маг","Скорость в скрытности","Шаг за спину","Невидимость","Засада из приседа","Тьма ускоряет и бьёт сильнее","Исчезновение"},
        {"Рунный кузнец","Мастер рун","Громобоец","Восстановление с посохом. Магия заряжает клинок","Руна грома","Руна и защита","Экономия с посохом","Тяжёлый удар оглушает и бьёт током","Грозовая броня"},
        {"Чернокнижник","Владыка проклятий","Жнец душ","Сильная тьма. При ранах растёт мана","Жатва","Сила и лечение","Урон по ослабленным","Вампиризм","Пир душ"}
    };
    static final String[] titles={"Источник","Лёгкий шаг","Стеклянная пушка","Магия крови","Вечная мерзлота","Грозовой проводник","Вампиризм","Последний рубеж","","","","","","Поток","Руна оружия"};
    static final String[] info={"+30 к запасу маны","Чаще уклоняйся","+55% к урону чар, −30% здоровья","5 маны за 1 здоровье при нехватке. Не смертельно.","Раскол льда наносит ещё 5 урона","Две лишние цели молнии","Лечение от урона чар","Барьер при трёх сердцах раз в 30 с","","","","","","+4 маны в секунду","После чар заряди стрелу или тяжёлый удар"};
    static class Sky extends Screen {
        int selected=-1,job,reset,lit=-1,oldMask=view.talents;
        long unlocked;
        String[] small={"Запас","Шаг","Стекло","Кровь","Мерзлота","Гроза","Жатва","Рубеж","Приём I","Приём II","Ветка I","Ветка II","Вершина","Поток","Руна"};
        double zoom=1,ox,oy;
        static int[] xs={-58,58,-103,-34,34,103,-112,-38, -40,40,-54,54,0,38,112};
        static int[] ys={0,0,-34,-34,-34,-34,-70,-70,38,38,73,73,105,-70,-70};
        Sky(){super(Text.literal("Созвездия"));job=Math.max(0,view.job);}
        public boolean shouldPause(){return false;}
        int cx(){return (width-128)/2;}
        int px(int i){return (int)(cx()+ox+xs[i]*zoom);}
        int py(int i){return (int)(height/2-12+oy+ys[i]*zoom);}
        void txt(DrawContext d,String text,int x,int y,int c){d.drawTextWithShadow(textRenderer,text,x,y,c);}
        void path(DrawContext d,int a,int b){
            int x=px(a),y=py(a),u=px(b),v=py(b);
            int steps=1+Math.max(Math.abs(x-u),Math.abs(y-v));
            for(int j=0;j<=steps;j++){
                int m=x+(u-x)*j/steps,n=y+(v-y)*j/steps;
                if((n>y+6&&n<y+20)||(n>v+6&&n<v+20))continue;
                d.fill(m,n,m+2,n+2,view.has(a)&&view.has(b)?gold:0x99518499);
            }
        }
        public void render(DrawContext d,int mx,int my,float delta){
            int edge=width-128;
            if(oldMask!=view.talents){
                lit=Integer.numberOfTrailingZeros(view.talents&~oldMask);
                unlocked=System.nanoTime();oldMask=view.talents;
            }
            double t=System.nanoTime()/1e9;
            d.fillGradient(0,0,width,height,0xfc030918,0xfc112a39);
            for(int x=0;x<edge;x+=3){
                int y=(int)(height*.27+18*Math.sin(t*.38+x*.04)+9*Math.sin(x*.09));
                d.fillGradient(x,y-38,x+3,y,0x006be0cd,0x486be0cd);
                d.fillGradient(x,y,x+3,y+22,0x486be0cd,0x005434aa);
            }
            for(int j=0;j<90;j++){
                int x=(j*197+19)%edge,y=(j*j*17+23)%height;
                d.fill(x,y,x+1,y+1,0x99deeeff);
            }
            d.enableScissor(0,18,edge,height-21);
            for(int i=0;i<xs.length;i++)if(Progress.parents[i]>=0)path(d,i,Progress.parents[i]);
            path(d,10,12);path(d,11,12);path(d,8,9);path(d,0,1);
            for(int i=0;i<xs.length;i++){
                int x=px(i),y=py(i),col=view.has(i)?gold:view.available(i)?blue:0xff778091;
                if(selected==i||Math.hypot(x-mx,y-my)<10)d.drawBorder(x-10,y-10,21,21,white);
                int r=5+(int)(2*Math.sin(t*3+i));
                if(glow&&view.has(i))d.fill(x-r,y-r,x+r,y+r,0x52e7c171);
                int spread=(int)((System.nanoTime()-unlocked)/40000000L);
                if(lit==i&&spread>=0&&spread<18)d.drawBorder(x-spread,y-spread,spread*2+1,spread*2+1,gold);
                d.fill(x-1,y-6,x+2,y+7,col);d.fill(x-6,y-1,x+7,y+2,col);
                d.fill(x-2,y-2,x+3,y+3,col);d.fill(x,y,x+1,y+1,white);
                if(zoom>=.85)d.drawCenteredTextWithShadow(textRenderer,small[i],x,y+9,col);
            }
            d.disableScissor();
            txt(d,"✦ "+Integer.bitCount(view.talents)+"/9  •  "+view.points+" очк.  •  "+jobs[job][0],5,5,gold);
            txt(d,"Колесо: масштаб • ЛКМ: двигать",4,height-16,blue);
            d.fill(edge,0,width,height,0xfa0b1826);d.drawBorder(edge,0,128,height,0xff79684f);
            String[] j=jobs[job];int x=edge+6;
            txt(d,view.job<0?"< "+j[0]+" >":j[0],x,9,gold);
            String desc=selected<0?j[3]:name(selected)+"\n"+detail(selected);
            if(selected>=0)desc+="\n"+(view.has(selected)?"Открыто":view.available(selected)?"1 очко или 3 ур.":"Нужна предыдущая звезда или другая ветвь");
            int y=27;
            for(var line:textRenderer.wrapLines(Text.literal(desc),116)){d.drawText(textRenderer,line,x,y,white,false);y+=10;}
            button(d,edge,113,view.job<0?"Выбрать класс":selected<0?"Выбери звезду":view.has(selected)?"Изучено":"Изучить");
            button(d,edge,135,reset>0?"Сбросить? 5 ур.":"Сброс класса");
            String[] settings={"Частицы: "+density,"Свечение: "+yn(glow),"Вспышки: "+yn(blink),"Тряска: "+yn(shake)};
            for(int i=0;i<4;i++)txt(d,settings[i],x,162+i*14,blue);
            if(view.notice.startsWith("Нужно")||view.notice.startsWith("Для сброса"))txt(d,textRenderer.trimToWidth(view.notice,116),x,height-14,gold);
        }
        String yn(boolean v){return v?"да":"нет";}
        String name(int i){return switch(i){case 8,9->jobs[job][i-4];case 10,11->jobs[job][i-9];case 12->jobs[job][8];default->titles[i];};}
        String detail(int i){return switch(i){case 8->"Классовый приём";case 9->"Приём в приседе";case 10,11->jobs[job][i-4];case 12->"Высшая способность";default->info[i];};}
        void button(DrawContext d,int x,int y,String label){d.fill(x+4,y,width-4,y+18,0xff204657);txt(d,label,x+9,y+5,gold);}
        public boolean mouseScrolled(double x,double y,double h,double v){zoom=Math.clamp(zoom+.15*v,.55,2.4);return true;}
        public boolean mouseDragged(double x,double y,int b,double dx,double dy){
            if(x<width-128){ox=Math.clamp(ox+dx,-270,270);oy=Math.clamp(oy+dy,-260,260);}return true;
        }
        public boolean mouseClicked(double x,double y,int b){
            if(x<width-128){
                reset=0;
                for(int i=0;i<xs.length;i++)if(Math.hypot(px(i)-x,py(i)-y)<12)selected=i;
            }else if(y<24&&view.job<0){job=Math.floorMod(job+(x<width-64?-1:1),8);selected=-1;}
            else if(y>=113&&y<131){
                reset=0;
                if(view.job<0)run(client,8,100+job);else if(selected>=0)run(client,8,selected);
            }else if(y>=135&&y<153){if(reset++>0){run(client,8,99);reset=0;selected=-1;}}
            else if(y>=160&&y<216){
                switch((int)(y-160)/14){case 0->density=(density+1)%3;case 1->glow=!glow;case 2->blink=!blink;case 3->shake=!shake;}
                prefs();
            }
            return true;
        }
    }
}
