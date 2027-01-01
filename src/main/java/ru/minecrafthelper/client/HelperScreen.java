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
                for(int i=0;i<HelperColors.count();i++){
                    final int index=i; int row=i/4,col=i%4;
                    addRenderableWidget(new TranslucentButton(l+20+col*87,y+row*34,82,28,
                        Component.literal("■ "+HelperColors.nameAt(index)).withStyle(st->st.withColor(HelperColors.colorAt(index))),
                        b->{HelperColors.select(index);rebuild();},HelperColors.selectedIndex()==index));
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
        g.fill(l,t,l+pw,t+ph,HelperAppearance.fillColor());\n        drawTemplate(g,l,t,pw,ph);
        drawFrame(g,l,t,pw,ph);
        g.drawCenteredString(font,"Minecraft Helper",width/2,t+39,HelperColors.color());
        // Header controls are rendered outside the content scissor.
        for(int i=0;i<Math.min(4,renderables.size());i++)renderables.get(i).render(g,mx,my,pt);
        g.enableScissor(l+4,t+58,l+pw-4,t+ph-5);
        for(int i=4;i<renderables.size();i++)renderables.get(i).render(g,mx,my,pt);
        g.disableScissor();
        if((page.equals("ores")||page.equals("structures"))&&listSize>Math.max(1,(ph-125)/25)){
            int trackX=l+pw-13,trackTop=t+66,trackBottom=t+ph-52,trackH=Math.max(20,trackBottom-trackTop);
            g.fill(trackX,trackTop,trackX+3,trackBottom,0x665E6872);
            int visible=Math.max(1,(ph-125)/25),max=Math.max(1,listSize-visible);
            int thumbH=Math.max(13,trackH*visible/listSize);
            int thumbY=trackTop+(int)Math.round((trackH-thumbH)*scrollPosition/max);
            g.fill(trackX-1,thumbY,trackX+4,thumbY+thumbH,HelperColors.color());
            g.drawCenteredString(font,"⌄",trackX-5,trackBottom+1,HelperColors.color());
        }
        g.pose().popPose();
    }
    private void drawFrame(GuiGraphics g,int x,int y,int w,int h){
        int template=HelperAppearance.templateIndex(),accent=HelperAppearance.templatePrimary();
        if(template==0){
            g.fill(x,y,x+w,y+2,HelperColors.color());g.fill(x,y+h-2,x+w,y+h,HelperColors.color());
            g.fill(x,y,x+2,y+h,HelperColors.color());g.fill(x+w-2,y,x+w,y+h,HelperColors.color());return;
        }
        g.fill(x,y,x+w,y+3,accent);g.fill(x,y+h-3,x+w,y+h,accent);
        g.fill(x,y,x+3,y+h,accent);g.fill(x+w-3,y,x+w,y+h,accent);
        g.fill(x+8,y+7,x+42,y+9,0xAAFFFFFF);g.fill(x+w-42,y+h-9,x+w-8,y+h-7,0xAAFFFFFF);
        if(template==4){
            g.fill(x+3,y+3,x+15,y+5,0xFFFF8A35);g.fill(x+3,y+3,x+5,y+15,0xFFFF8A35);
            g.fill(x+w-15,y+h-5,x+w-3,y+h-3,0xFFFF8A35);g.fill(x+w-5,y+h-15,x+w-3,y+h-3,0xFFFF8A35);
        } else if(template==3){
            g.fill(x+5,y+5,x+18,y+7,0xFFFFFFFF);g.fill(x+5,y+5,x+7,y+18,0xFFFFFFFF);
            g.fill(x+w-18,y+h-7,x+w-5,y+h-5,0xFFFFFFFF);
        } else if(template==8){
            g.fill(x+5,y+5,x+w-5,y+6,0xAAFFFFFF);g.fill(x+5,y+h-6,x+w-5,y+h-5,0xAAFFFFFF);
        }
    }

    private void drawTemplate(GuiGraphics g,int x,int y,int w,int h){
        int template=HelperAppearance.templateIndex();
        if(template==0)return;
        switch(template){
            case 1:
                for(int i=0;i<8;i++){int px=x+18+(i*47)%(Math.max(1,w-42));int py=y+68+(i*31)%(Math.max(1,h-100));g.fill(px,py,px+22,py+7,0x335E7D38);g.fill(px+7,py+7,px+30,py+13,0x33404F2D);}break;
            case 2:
                for(int i=0;i<7;i++){int py=y+70+i*31;if(py<y+h-12)g.fill(x+12+(i%2)*18,py,x+w-12,py+1,0x4435D9F0);}break;
            case 3:
                for(int i=0;i<9;i++){int px=x+20+(i*41)%(Math.max(1,w-40));int py=y+68+(i*29)%(Math.max(1,h-90));g.fill(px,py,px+5,py+5,0x55FFFFFF);g.fill(px-3,py+2,px+8,py+3,0x55FFFFFF);}break;
            case 4:
                for(int i=0;i<10;i++){int px=x+15+(i*37)%(Math.max(1,w-30));int py=y+70+(i*23)%(Math.max(1,h-90));g.fill(px,py,px+3,py+8,0x66FF6A28);}break;
            case 5:
                int[] rainbow={0x22FF5555,0x22FFAA33,0x22FFFF55,0x2233DD77,0x223399FF,0x228855DD};
                for(int i=0;i<rainbow.length;i++)g.fill(x+8,y+68+i*8,x+w-8,y+72+i*8,rainbow[i]);break;
            case 6:
                for(int i=0;i<9;i++){int px=x+12+(i*33)%(Math.max(1,w-24));g.fill(px,y+68,px+2,y+h-12,0x3376A85A);}break;
            case 7:
                for(int i=0;i<18;i++){int px=x+12+(i*23)%(Math.max(1,w-24));int py=y+66+(i*17)%(Math.max(1,h-78));g.fill(px,py,px+2,py+2,0x88DCCBFF);}break;
            case 8:
                for(int i=0;i<6;i++){int py=y+72+i*35;if(py<y+h-8)g.fill(x+8,py,x+w-8,py+1,0x2239F5E5);}break;
        }
    }

    @Override public boolean isPauseScreen(){return false;}

    private static class TranslucentButton extends Button {
        private final boolean selected;
        protected TranslucentButton(int x,int y,int w,int h,Component message,OnPress press,boolean selected){
            super(x,y,w,h,message,press,Button.DEFAULT_NARRATION);this.selected=selected;
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float pt){
            int bg=selected?0xB944BFAE:(isHoveredOrFocused()?0xA0446470:0x78303A46);
            g.fill(getX(),getY(),getX()+width,getY()+height,bg);
            int c=selected?HelperColors.color():0xFFEEEEEE;
            if(isHoveredOrFocused()||selected){g.fill(getX(),getY(),getX()+width,getY()+1,HelperColors.color());g.fill(getX(),getY()+height-1,getX()+width,getY()+height,HelperColors.color());}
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
