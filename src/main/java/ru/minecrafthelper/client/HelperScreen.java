package ru.minecrafthelper.client;

import net.minecraft.client.Minecraft;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.minecrafthelper.HelperNetwork;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/** Compact translucent two-tab helper screen. */
public class HelperScreen extends Screen {
    private static String savedTab="Поиск", savedPage="root";
    private static String savedPendingId="", savedPendingName="", savedPendingType="";
    private String tab=savedTab, page=savedPage;
    private String pendingId=savedPendingId, pendingName=savedPendingName, pendingType=savedPendingType;
    private boolean paletteOpen=false;
    private final long openedAt=Util.getMillis();
    private double scrollPosition=0.0, scrollTarget=0.0;
    private int listSize=0;
    private static final List<Mark> MARKS = new ArrayList<>();
    private static boolean marksLoaded=false;
    private static int editingMark=-1, deleteConfirm=-1;
    private EditBox markNoteBox;
    private static final class Mark { final String dimension; final int x,y,z; String note;
        Mark(String dimension,int x,int y,int z,String note){this.dimension=dimension;this.x=x;this.y=y;this.z=z;this.note=note;} }
    private static Path marksFile(){return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("minecrafthelper-marks.txt");}
    private static void loadMarks(){
        if(marksLoaded)return; marksLoaded=true;
        try{Path f=marksFile();if(!Files.exists(f))return;for(String line:Files.readAllLines(f,StandardCharsets.UTF_8)){
            String[] a=line.split("\\|",-1);if(a.length!=5)continue;
            try{String dim=new String(Base64.getDecoder().decode(a[0]),StandardCharsets.UTF_8);String note=new String(Base64.getDecoder().decode(a[4]),StandardCharsets.UTF_8);MARKS.add(new Mark(dim,Integer.parseInt(a[1]),Integer.parseInt(a[2]),Integer.parseInt(a[3]),note));}catch(Exception ignored){}
        }}catch(Exception ignored){}
    }
    private static void saveMarks(){try{Path f=marksFile();Files.createDirectories(f.getParent());List<String> lines=new ArrayList<>();for(Mark m:MARKS)lines.add(Base64.getEncoder().encodeToString(m.dimension.getBytes(StandardCharsets.UTF_8))+"|"+m.x+"|"+m.y+"|"+m.z+"|"+Base64.getEncoder().encodeToString(m.note.getBytes(StandardCharsets.UTF_8)));Files.write(f,lines,StandardCharsets.UTF_8);}catch(Exception ignored){}}

    private static final int PANEL_W=390, PANEL_H=340;
    private static final net.minecraft.resources.ResourceLocation THEME_TEXTURE =
            new net.minecraft.resources.ResourceLocation("minecrafthelper", "textures/gui/theme_atlas.png");
    public HelperScreen(){super(Component.literal("Minecraft Helper"));}
    private void saveState(){savedTab=tab;savedPage=page;savedPendingId=pendingId;savedPendingName=pendingName;savedPendingType=pendingType;}
    @Override public void onClose(){saveState();Panel3DRenderer.setLocalOpen(false);HelperNetwork.setPanelOpen(false);super.onClose();}
    @Override protected void init(){HelperAppearance.load();rebuild();}
    private int panelW(){return Math.min(PANEL_W, Math.max(300, width-16));}
    private int panelH(){return Math.min(PANEL_H, Math.max(260, height-16));}
    private int left(){return (width-panelW())/2;}
    private int top(){return (height-panelH())/2;}
    private void back(){
        if(!pendingId.isEmpty()){pendingId="";pendingName="";pendingType="";rebuild();return;}
        switch(page){case "ores","structures" -> page="root";case "world","nether","end" -> page="structures";case "customize_colors","customize_fill","customize_templates" -> page="customize";case "marks","customize" -> page="root";default -> {tab="Поиск";page="root";}}
        rebuild();
    }
    private void choose(String id,String name,String type){
        if(id.equals(pendingId)&&type.equals(pendingType)){
            if(type.equals("ore")){OreScanner.selectCommonOre(id);if(minecraft.player!=null)minecraft.player.displayClientMessage(Component.literal("§aПоиск запущен: "+name),false);}
            else {HelperNetwork.locateStructure(id,name);}
            onClose();
        } else {pendingId=id;pendingName=name;pendingType=type;rebuild();}
    }
    private void addAction(String text,int x,int y,int w,int h,Runnable action,boolean selected){
        addRenderableWidget(new TranslucentButton(x,y,w,h,Component.literal(text),b->action.run(),selected));
    }
    private void rebuild(){
        clearWidgets(); listSize=0; int l=left(),t=top(); int pw=panelW(), ph=panelH();
        addAction("✕",l+8,t+8,25,20,this::onClose,false);
        addAction("← Назад",l+38,t+8,78,20,this::back,false);
        addAction("Поиск",l+121,t+8,Math.min(90,pw/4),20,()->{tab="Поиск";page="root";pendingId="";rebuild();},tab.equals("Поиск"));
        addAction("Помощь",l+pw-Math.min(90,pw/4)-8,t+8,Math.min(90,pw/4),20,()->{tab="Помощь";page="root";pendingId="";rebuild();},tab.equals("Помощь"));
        int y=t+66;
        if(tab.equals("Поиск")){
            if(page.equals("root")){
                addAction("Поиск руд",l+45,y,300,25,()->{page="ores";pendingId="";rebuild();},false);
                addAction("Поиск структур",l+45,y+35,300,25,()->{page="structures";pendingId="";rebuild();},false);
            } else if(page.equals("customize")){
                addAction("1. Расцветка меню",l+38,y,Math.min(314,pw-76),28,()->{page="customize_colors";rebuild();},false);
                addAction("2. Заливка фона",l+38,y+38,Math.min(314,pw-76),28,()->{page="customize_fill";rebuild();},false);
                addAction("3. Шаблоны оформления",l+38,y+76,Math.min(314,pw-76),28,()->{page="customize_templates";rebuild();},false);
                addAction("Сейчас: "+HelperColors.name()+" · "+HelperAppearance.fillName(HelperAppearance.fillIndex())+" · "+HelperAppearance.templateName(HelperAppearance.templateIndex()),
                    l+20,y+119,Math.min(350,pw-40),25,()->{},false);
            } else if(page.equals("customize_colors")){
                boolean templateLocksColors = HelperAppearance.templateIndex()!=0;
                int paletteOffset = templateLocksColors ? 30 : 0;
                for(int i=0;i<HelperColors.count();i++){
                    final int index=i; int row=i/4,col=i%4;
                    addRenderableWidget(new TranslucentButton(l+20+col*87,y+paletteOffset+row*34,82,28,
                        Component.literal("■ "+HelperColors.nameAt(index)).withStyle(st->st.withColor(HelperColors.colorAt(index))),
                        b->{HelperColors.select(index);rebuild();},HelperColors.selectedIndex()==index,templateLocksColors));
                }
            } else if(page.equals("customize_fill")){
                for(int i=0;i<HelperAppearance.fillCount();i++){
                    final int index=i; int row=i/2,col=i%2;
                    addRenderableWidget(new TranslucentButton(l+30+col*165,y+row*36,155,30,
                        Component.literal(HelperAppearance.fillName(index)),
                        b->{HelperAppearance.selectFill(index);rebuild();},HelperAppearance.fillIndex()==index));
                }
            } else if(page.equals("customize_templates")){
                for(int i=0;i<HelperAppearance.templateCount();i++){
                    final int index=i; int row=i/3,col=i%3;
                    addRenderableWidget(new TranslucentButton(l+20+col*116,y+row*38,108,32,
                        Component.literal(HelperAppearance.templateName(index)),
                        b->{HelperAppearance.selectTemplate(index);rebuild();},HelperAppearance.templateIndex()==index));
                }
            } else if(page.equals("ores")){
                String dim=minecraft.level==null?"minecraft:overworld":minecraft.level.dimension().location().toString();
                String[] names,ids;
                if(dim.equals("minecraft:the_nether")){
                    names=new String[]{"Золото Нижнего мира","Кварц Нижнего мира","Древние обломки"};
                    ids=new String[]{"gold","quartz","debris"};
                } else if(dim.equals("minecraft:the_end")) {
                    names=new String[0]; ids=new String[0];
                } else {
                    names=new String[]{"Уголь","Железо","Золото","Медь","Лазурит","Редстоун","Алмазы","Изумруды"};
                    ids=new String[]{"coal","iron","gold","copper","lapis","redstone","diamond","emerald"};
                }
                listSize=ids.length; int visible=Math.max(1,(ph-125)/25); scrollTarget=Math.max(0,Math.min(scrollTarget,Math.max(0,listSize-visible)));
                int first=(int)Math.floor(scrollPosition);
                for(int i=first;i<Math.min(ids.length,first+visible+1);i++){final String id=ids[i],name=names[i];String label=id.equals(pendingId)?"Продолжить? — "+name:name;
                    addAction(label,l+Math.max(20,(pw-300)/2),y+(int)Math.round((i-scrollPosition)*25.0),Math.min(300,pw-40),22,()->choose(id,name,"ore"),id.equals(pendingId));}
                addAction("Остановить поиск руд",l+Math.max(20,(pw-300)/2),t+ph-31,Math.min(300,pw-40),21,()->{OreScanner.stop();pendingId="";rebuild();},false);
            } else if(page.equals("structures")){
                String dim=minecraft.level==null?"minecraft:overworld":minecraft.level.dimension().location().toString();
                String[] names,ids;
                if(dim.equals("minecraft:the_nether")){names=new String[]{"Бастион","Крепость Нижнего мира"};ids=new String[]{"minecraft:bastion_remnant","minecraft:fortress"};}
                else if(dim.equals("minecraft:the_end")){names=new String[]{"Город Края"};ids=new String[]{"minecraft:end_city"};}
                else {names=new String[]{"Деревня","Крепость","Древний город","Лесной особняк","Храм пустыни","Храм джунглей","Океанический монумент","Разрушенный портал"};ids=new String[]{"minecraft:village_plains","minecraft:stronghold","minecraft:ancient_city","minecraft:mansion","minecraft:desert_pyramid","minecraft:jungle_pyramid","minecraft:ocean_monument","minecraft:ruined_portal"};}
                listSize=ids.length; int visible=Math.max(1,(ph-125)/25); scrollTarget=Math.max(0,Math.min(scrollTarget,Math.max(0,listSize-visible)));
                int first=(int)Math.floor(scrollPosition);
                for(int i=first;i<Math.min(ids.length,first+visible+1);i++){final String id=ids[i],name=names[i];String label=id.equals(pendingId)?"Продолжить? — "+name:name;
                    addAction(label,l+Math.max(20,(pw-300)/2),y+(int)Math.round((i-scrollPosition)*25.0),Math.min(300,pw-40),22,()->choose(id,name,"structure"),id.equals(pendingId));}
                addAction("Остановить навигацию",l+Math.max(20,(pw-300)/2),t+ph-31,Math.min(300,pw-40),21,()->{StructureTracker.clear();pendingId="";rebuild();},false);
            }
        } else {
            if(page.equals("marks")){
                loadMarks();
                addAction("＋ Сохранить метку",l+45,y,300,25,()->{
                    if(minecraft.player==null||minecraft.level==null)return;
                    var pos=minecraft.player.blockPosition();MARKS.add(0,new Mark(minecraft.level.dimension().location().toString(),pos.getX(),pos.getY(),pos.getZ(),""));
                    editingMark=0;deleteConfirm=-1;saveMarks();rebuild();
                },false);
                int rowY=y+34;
                if(editingMark>=0&&editingMark<MARKS.size()){
                    Mark m=MARKS.get(editingMark);markNoteBox=new EditBox(font,l+45,rowY,245,22,Component.literal("Заметка"));
                    markNoteBox.setMaxLength(20);markNoteBox.setValue(m.note);addRenderableWidget(markNoteBox);
                    addAction("Сохранить",l+295,rowY,75,22,()->{m.note=markNoteBox==null?"":markNoteBox.getValue();saveMarks();editingMark=-1;rebuild();},false);rowY+=29;
                }
                int shown=Math.max(1,(ph-(rowY-t)-75)/34);
                for(int i=0;i<MARKS.size()&&i<shown;i++){
                    final int idx=i;Mark m=MARKS.get(i);String label=(m.note.isEmpty()?"Метка":m.note)+" ["+m.x+", "+m.y+", "+m.z+"]";
                    // Pencil edits only the note; the main row activates navigation.
                    addAction("✎",l+35,rowY+i*34,30,27,()->{editingMark=idx;deleteConfirm=-1;rebuild();},idx==editingMark);
                    addAction(label,l+68,rowY+i*34,235,27,()->{
                        Mark chosen=MARKS.get(idx);
                        StructureTracker.setMarkerTarget(chosen.note,chosen.dimension,chosen.x,chosen.y,chosen.z);
                        if(minecraft.player!=null)minecraft.player.displayClientMessage(Component.literal("§aМетка выбрана как цель навигации"),false);
                        onClose();
                    },false);
                    addAction(deleteConfirm==idx?"?":"✕",l+307,rowY+i*34,38,27,()->{
                        if(deleteConfirm==idx){MARKS.remove(idx);if(editingMark==idx)editingMark=-1;else if(editingMark>idx)editingMark--;deleteConfirm=-1;saveMarks();}else deleteConfirm=idx;rebuild();
                    },deleteConfirm==idx);
                }
            } else {
                addAction("Вернуться к месту смерти",l+45,y,300,25,HelperNetwork::returnToDeath,false);
                addAction("Метки",l+45,y+35,300,25,()->{page="marks";rebuild();},false);
            }
        }
        // Open the customization studio from the main page.
        if(page.equals("root") && tab.equals("Поиск")) {
            addAction("✦",l+pw-38,t+ph-31,28,21,()->{page="customize";rebuild();},false);
        }
    }
    @Override public boolean mouseScrolled(double mx,double my,double delta){
        int l=left(),t=top(),ph=panelH(),pw=panelW();
        if(tab.equals("Поиск")&&(page.equals("ores")||page.equals("structures"))&&listSize>0
                &&mx>=l+8&&mx<=l+pw-8&&my>=t+58&&my<=t+ph-42){
            int visible=Math.max(1,(ph-125)/25); int max=Math.max(0,listSize-visible);
            scrollTarget=Math.max(0,Math.min(max,scrollTarget-Math.signum(delta)));
            return true;
        }
        return super.mouseScrolled(mx,my,delta);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float pt){
        if(tab.equals("Поиск")&&(page.equals("ores")||page.equals("structures"))){
            double difference=scrollTarget-scrollPosition;
            if(Math.abs(difference)>0.001){
                scrollPosition+=difference*Math.min(1.0,Math.max(0.18,pt*0.35+0.18));
                if(Math.abs(scrollTarget-scrollPosition)<0.015)scrollPosition=scrollTarget;
                rebuild();
            }
        }
        float appear = Math.min(1.0F, Math.max(0.0F, (Util.getMillis()-openedAt)/260.0F));
        float eased = 1.0F-(1.0F-appear)*(1.0F-appear)*(1.0F-appear);
        float scale = 0.94F + 0.06F*eased;
        int l=left(),t=top(),pw=panelW(),ph=panelH();
        g.pose().pushPose();
        g.pose().translate(width/2.0, height/2.0 + (1.0F-eased)*7.0F, 0.0);
        g.pose().scale(scale,scale,1.0F);
        g.pose().translate(-width/2.0, -height/2.0, 0.0);
        g.fill(l,t,l+pw,t+ph,HelperAppearance.fillColor());
        drawTemplate(g,l,t,pw,ph);
        drawFrame(g,l,t,pw,ph);
        g.drawCenteredString(font,"Minecraft Helper",width/2,t+39,HelperAppearance.templatePrimary());
        // Header controls are rendered outside the content scissor.
        for(int i=0;i<Math.min(4,renderables.size());i++)renderables.get(i).render(g,mx,my,pt);
        g.enableScissor(l+4,t+58,l+pw-4,t+ph-5);
        for(int i=4;i<renderables.size();i++)renderables.get(i).render(g,mx,my,pt);
        if(tab.equals("Поиск")&&page.equals("customize_colors")&&HelperAppearance.templateIndex()!=0){
            g.drawCenteredString(font,"Кастомизация цветов при выбранном",width/2,t+70,0xFFE0E0E0);
            g.drawCenteredString(font,"шаблоне запрещена",width/2,t+82,0xFFE0E0E0);
        }
        g.disableScissor();
        if((page.equals("ores")||page.equals("structures"))&&listSize>Math.max(1,(ph-125)/25)){
            int trackX=l+pw-13,trackTop=t+66,trackBottom=t+ph-52,trackH=Math.max(20,trackBottom-trackTop);
            g.fill(trackX,trackTop,trackX+3,trackBottom,0x665E6872);
            int visible=Math.max(1,(ph-125)/25),max=Math.max(1,listSize-visible);
            int thumbH=Math.max(13,trackH*visible/listSize);
            int thumbY=trackTop+(int)Math.round((trackH-thumbH)*scrollPosition/max);
            g.fill(trackX-1,thumbY,trackX+4,thumbY+thumbH,HelperAppearance.templatePrimary());
            g.drawCenteredString(font,"⌄",trackX-5,trackBottom+1,HelperColors.color());
        }
        g.pose().popPose();
    }
    private void drawFrame(GuiGraphics g,int x,int y,int w,int h){
        int theme=HelperAppearance.templateIndex();
        int a=HelperAppearance.templatePrimary();
        int dark=0xCC101820;
        // Every preset has its own silhouette and corner language.
        switch(theme){
            case 0: // engraved classic metal
                g.fill(x,y,x+w,y+2,a);g.fill(x,y+h-2,x+w,y+h,a);
                g.fill(x,y,x+2,y+h,a);g.fill(x+w-2,y,x+w,y+h,a);
                g.fill(x+5,y+5,x+w-5,y+6,0x99FFFFFF);
                g.fill(x+5,y+h-6,x+w-5,y+h-5,0x6699AABB);
                for(int c=0;c<4;c++){int cx=(c%2==0?x+5:x+w-10),cy=(c<2?y+5:y+h-10);g.fill(cx,cy,cx+5,cy+5,a);g.fill(cx+1,cy+1,cx+4,cy+4,dark);}
                break;
            case 1: // tactical camo plates and rivets
                g.fill(x+4,y,x+w-4,y+4,a);g.fill(x+4,y+h-4,x+w-4,y+h,a);
                g.fill(x,y+4,x+4,y+h-4,a);g.fill(x+w-4,y+4,x+w,y+h-4,a);
                for(int i=0;i<4;i++){int cx=(i%2==0?x+4:x+w-18),cy=(i<2?y+4:y+h-18);g.fill(cx,cy,cx+14,cy+3,0xFF1E321F);g.fill(cx,cy,cx+3,cy+14,0xFF1E321F);g.fill(cx+5,cy+5,cx+9,cy+9,0xFFD4D0A0);}
                for(int i=0;i<w-40;i+=24)g.fill(x+22+i,y+1,x+31+i,y+3,0x887D9950);
                break;
            case 2: // layered water currents
                g.fill(x+7,y,x+w-7,y+2,a);g.fill(x+7,y+h-2,x+w-7,y+h,a);
                g.fill(x,y+7,x+2,y+h-7,a);g.fill(x+w-2,y+7,x+w,y+h-7,a);
                for(int i=0;i<4;i++){int off=i*4;g.fill(x+12+off,y+4,x+38+off,y+5,0xAA8DF7FF);g.fill(x+w-38-off,y+h-5,x+w-12-off,y+h-4,0xAA8DF7FF);}
                break;
            case 3: // crystalline ice corners
                g.fill(x+10,y,x+w-10,y+2,a);g.fill(x+10,y+h-2,x+w-10,y+h,a);
                g.fill(x,y+10,x+2,y+h-10,a);g.fill(x+w-2,y+10,x+w,y+h-10,a);
                for(int i=0;i<4;i++){int cx=(i%2==0?x+3:x+w-15),cy=(i<2?y+3:y+h-15);g.fill(cx+5,cy,cx+7,cy+12,0xFFEAFBFF);g.fill(cx,cy+5,cx+12,cy+7,0xFFEAFBFF);g.fill(cx+2,cy+2,cx+10,cy+10,a);}
                break;
            case 4: // jagged obsidian and lava
                g.fill(x+5,y,x+w-5,y+3,0xFF301719);g.fill(x+5,y+h-3,x+w-5,y+h,0xFF301719);
                g.fill(x,y+5,x+3,y+h-5,0xFF301719);g.fill(x+w-3,y+5,x+w,y+h-5,0xFF301719);
                for(int i=0;i<5;i++){int cx=x+10+i*18;g.fill(cx,y,cx+5,y+5,0xFFFF542E);g.fill(cx+2,y+2,cx+4,y+10,0xFFFF9A32);g.fill(x+w-15-i*18,y+h-5,x+w-10-i*18,y+h,0xFFFF542E);}
                break;
            case 5: // iridescent segmented frame
                int[] rainbow={0xFFFF5555,0xFFFFAA33,0xFFFFFF55,0xFF55DD77,0xFF5599FF,0xFFBB66FF};
                for(int i=0;i<rainbow.length;i++){int xx=x+i*w/rainbow.length;g.fill(xx,y,xx+w/rainbow.length+1,y+3,rainbow[i]);g.fill(xx,y+h-3,xx+w/rainbow.length+1,y+h,rainbow[i]);}
                g.fill(x,y+5,x+3,y+h-5,0xFFFF77CC);g.fill(x+w-3,y+5,x+w,y+h-5,0xFF66CCFF);
                break;
            case 6: // vines and leaves
                g.fill(x+5,y,x+w-5,y+2,0xFF466F36);g.fill(x+5,y+h-2,x+w-5,y+h,0xFF466F36);
                g.fill(x,y+5,x+2,y+h-5,0xFF466F36);g.fill(x+w-2,y+5,x+w,y+h-5,0xFF466F36);
                for(int i=0;i<5;i++){int yy=y+12+i*23;g.fill(x+2,yy,x+8,yy+2,0xFF8DBB55);g.fill(x+6,yy-3,x+12,yy+3,0xFF75A84A);g.fill(x+w-12,yy-3,x+w-6,yy+3,0xFF75A84A);}
                break;
            case 7: // orbital angular frame and stars
                g.fill(x+12,y,x+w-12,y+2,a);g.fill(x+12,y+h-2,x+w-12,y+h,a);
                g.fill(x,y+12,x+2,y+h-12,a);g.fill(x+w-2,y+12,x+w,y+h-12,a);
                for(int i=0;i<4;i++){int cx=(i%2==0?x+3:x+w-12),cy=(i<2?y+3:y+h-12);g.fill(cx,cy,cx+9,cy+2,a);g.fill(cx,cy,cx+2,cy+9,a);g.fill(cx+4,cy+4,cx+6,cy+6,0xFFFFFFFF);}
                break;
            case 8: // neon double circuit rails
                g.fill(x+8,y+2,x+w-8,y+4,a);g.fill(x+8,y+h-4,x+w-8,y+h-2,a);
                g.fill(x+2,y+8,x+4,y+h-8,a);g.fill(x+w-4,y+8,x+w-2,y+h-8,a);
                g.fill(x+13,y+7,x+w-13,y+8,0x887BFFFF);g.fill(x+13,y+h-8,x+w-13,y+h-7,0x887BFFFF);
                for(int i=0;i<4;i++){int cx=(i%2==0?x+3:x+w-11),cy=(i<2?y+3:y+h-11);g.fill(cx,cy,cx+8,cy+2,0xFFFFFFFF);g.fill(cx,cy,cx+2,cy+8,0xFFFFFFFF);}
                break;
        }
    }

    private void drawTemplate(GuiGraphics g,int x,int y,int w,int h){
        int theme=HelperAppearance.templateIndex();
        if(theme<0||theme>8)return;
        // Tile the material over the complete panel instead of stretching one small square.
        int u=(theme%3)*64, v=(theme/3)*64;
        g.setColor(1.0F,1.0F,1.0F,0.30F);
        for(int py=y+2;py<y+h-2;py+=64){
            for(int px=x+2;px<x+w-2;px+=64){
                int tileW=Math.min(64,x+w-2-px);
                int tileH=Math.min(64,y+h-2-py);
                g.blit(THEME_TEXTURE,px,py,tileW,tileH,u,v,64,64,192,192);
            }
        }
        g.setColor(1.0F,1.0F,1.0F,1.0F);
    }

    @Override public boolean isPauseScreen(){return false;}

    private static class TranslucentButton extends Button {
        private final boolean selected;
        protected TranslucentButton(int x,int y,int w,int h,Component message,OnPress press,boolean selected){
            this(x,y,w,h,message,press,selected,false);
        }
        protected TranslucentButton(int x,int y,int w,int h,Component message,OnPress press,boolean selected,boolean disabled){
            super(x,y,w,h,message,press,Button.DEFAULT_NARRATION);this.selected=selected;this.active=!disabled;
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float pt){
            int accent=HelperAppearance.templatePrimary();
            if(!active){
                g.fill(getX(),getY(),getX()+width,getY()+height,0x88777D84);
                g.fill(getX(),getY(),getX()+width,getY()+1,0x887F858B);
                g.drawCenteredString(Minecraft.getInstance().font,getMessage(),getX()+width/2,getY()+(height-8)/2,0xFF85898E);
                return;
            }
            int bg=selected?((accent&0x00FFFFFF)|0xD0000000):(isHoveredOrFocused()?0xD02F4652:0xB8202730);
            g.fill(getX(),getY(),getX()+width,getY()+height,bg);
            int c=selected?accent:0xFFFFFFFF;
            if(isHoveredOrFocused()||selected){g.fill(getX(),getY(),getX()+width,getY()+1,accent);g.fill(getX(),getY()+height-1,getX()+width,getY()+height,accent);}
            Component shown=getMessage();
            String raw=shown.getString();
            if(Minecraft.getInstance().font.width(raw)>width-10){
                String clipped=Minecraft.getInstance().font.plainSubstrByWidth(raw,width-18)+"…";
                shown=Component.literal(clipped);
            }
            g.drawCenteredString(Minecraft.getInstance().font,shown,getX()+width/2,getY()+(height-8)/2,c);
        }
    }
}
