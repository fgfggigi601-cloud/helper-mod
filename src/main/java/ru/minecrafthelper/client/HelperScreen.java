package ru.minecrafthelper.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.minecrafthelper.HelperNetwork;

/** Compact translucent two-tab helper screen. */
public class HelperScreen extends Screen {
    private String tab="Поиск", page="root";
    private String pendingId="", pendingName="", pendingType="";
    private boolean paletteOpen=false;
    private static final int PANEL_W=390, PANEL_H=340;
    public HelperScreen(){super(Component.literal("Minecraft Helper"));}
    @Override protected void init(){rebuild();}
    private float uiScale(){return Math.max(0.1F, Math.min(1.0F, Math.min((width-16.0F)/PANEL_W, (height-16.0F)/PANEL_H)));}
    private int panelWidth(){return Math.round(PANEL_W*uiScale());}
    private int panelHeight(){return Math.round(PANEL_H*uiScale());}
    private int left(){return (width-panelWidth())/2;}
    private int top(){return (height-panelHeight())/2;}
    private int scaledX(int x){return left()+Math.round((x-(width/2-PANEL_W/2))*uiScale());}
    private int scaledY(int y){return top()+Math.round((y-(height/2-PANEL_H/2))*uiScale());}
    private void back(){
        if(!pendingId.isEmpty()){pendingId="";pendingName="";pendingType="";rebuild();return;}
        switch(page){case "ores","structures" -> page="root";default -> {tab="Поиск";page="root";}}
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
        float scale=uiScale();
        addRenderableWidget(new TranslucentButton(scaledX(x),scaledY(y),Math.max(1,Math.round(w*scale)),
                Math.max(1,Math.round(h*scale)),Component.literal(text),b->action.run(),selected));
    }
    private void addColorAction(int colorIndex,int x,int y,int w,int h,Runnable action,boolean selected){
        float scale=uiScale();
        addRenderableWidget(new ColorSwatchButton(scaledX(x),scaledY(y),
                Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)),
                colorIndex,b->action.run(),selected));
    }
    private void rebuild(){
        clearWidgets(); int l=width/2-PANEL_W/2,t=height/2-PANEL_H/2;
        addAction("✕",l+8,t+8,25,20,this::onClose,false);
        addAction("← Назад",l+38,t+8,78,20,this::back,false);
        addAction("Поиск",l+125,t+8,110,20,()->{tab="Поиск";page="root";pendingId="";rebuild();},tab.equals("Поиск"));
        addAction("Помощь",l+240,t+8,110,20,()->{tab="Помощь";page="root";pendingId="";rebuild();},tab.equals("Помощь"));
        int y=t+66;
        if(tab.equals("Поиск")){
            if(page.equals("root")){
                addAction("Поиск руд",l+45,y,300,25,()->{page="ores";pendingId="";rebuild();},false);
                addAction("Поиск структур",l+45,y+35,300,25,()->{page="structures";pendingId="";rebuild();},false);
            } else if(page.equals("ores")){
                String[] names={"Уголь","Железо","Золото","Медь","Лазурит","Редстоун","Алмазы","Изумруды","Кварц Нижнего мира","Древние обломки"};
                String[] ids={"coal","iron","gold","copper","lapis","redstone","diamond","emerald","quartz","debris"};
                for(int i=0;i<ids.length;i++){final String id=ids[i],name=names[i];String label=id.equals(pendingId)?"Продолжить? — "+name:name;
                    addAction(label,l+45,y+i*23,300,21,()->choose(id,name,"ore"),id.equals(pendingId));}
                addAction("Остановить поиск руд",l+45,t+309,300,21,()->{OreScanner.stop();pendingId="";rebuild();},false);
            } else if(page.equals("structures")){
                String[] names,ids;
                if(minecraft != null && minecraft.level != null
                        && minecraft.level.dimension() == net.minecraft.world.level.Level.NETHER){
                    names=new String[]{"Бастион","Крепость Нижнего мира"};
                    ids=new String[]{"minecraft:bastion_remnant","minecraft:fortress"};
                } else if(minecraft != null && minecraft.level != null
                        && minecraft.level.dimension() == net.minecraft.world.level.Level.END){
                    names=new String[]{"Город Края"};
                    ids=new String[]{"minecraft:end_city"};
                } else {
                    names=new String[]{"Деревня","Крепость","Древний город","Лесной особняк","Храм пустыни","Храм джунглей","Океанический монумент","Разрушенный портал"};
                    ids=new String[]{"minecraft:village_plains","minecraft:stronghold","minecraft:ancient_city","minecraft:mansion","minecraft:desert_pyramid","minecraft:jungle_pyramid","minecraft:ocean_monument","minecraft:ruined_portal"};
                }
                for(int i=0;i<ids.length;i++){
                    final String id=ids[i],name=names[i];
                    String label=id.equals(pendingId)?"Продолжить? — "+name:name;
                    addAction(label,l+45,y+i*25,300,22,()->choose(id,name,"structure"),id.equals(pendingId));
                }
                addAction("Отменить поиск",l+45,t+309,300,21,()->{HelperNetwork.cancelStructureSearch();StructureTracker.clear();pendingId="";rebuild();},false);
            }
        } else {
            addAction("Вернуться к месту смерти",l+45,y,300,25,HelperNetwork::returnToDeath,false);
        }
        addAction("●",l+354,t+309,25,21,()->{paletteOpen=!paletteOpen;rebuild();},false);
        if(paletteOpen){
            int px=l+185, py=t+218;
            for(int i=0;i<HelperColors.count();i++){
                final int index=i; int row=i/4,col=i%4;
                addColorAction(index,px+col*32,py+row*32,26,26,
                        ()->{HelperColors.select(index);paletteOpen=false;rebuild();},
                        HelperColors.colorAt(index)==HelperColors.color());
            }
        }
    }
    @Override public void render(GuiGraphics g,int mx,int my,float pt){
        int l=left(),t=top(),pw=panelWidth(),ph=panelHeight();
        g.fill(l,t,l+pw,t+ph,0xC91A1A22);
        int edge=Math.max(1,Math.round(2*uiScale()));
        int accent=HelperColors.color();
        g.fill(l,t,l+pw,t+edge,accent);
        g.fill(l,t+ph-edge,l+pw,t+ph,accent);
        g.fill(l,t,l+edge,t+ph,accent);
        g.fill(l+pw-edge,t,l+pw,t+ph,accent);
        g.drawCenteredString(font,"Minecraft Helper",width/2,scaledY(height/2-PANEL_H/2+39),HelperColors.color());
        // The root-page hint used to overlap the second button (at t+101).
        if(tab.equals("Поиск")&&page.equals("root"))g.drawCenteredString(font,"Выбери, что хочешь найти",width/2,scaledY(height/2-PANEL_H/2+142),0xFFE5E5E5);
        if(tab.equals("Помощь"))g.drawCenteredString(font,"Возвращение к месту последней смерти",width/2,scaledY(height/2-PANEL_H/2+112),0xFFE5E5E5);
        super.render(g,mx,my,pt);
    }
    @Override public boolean isPauseScreen(){return false;}

    private static class ColorSwatchButton extends Button {
        private final int colorIndex;
        private final boolean selected;
        protected ColorSwatchButton(int x,int y,int w,int h,int colorIndex,OnPress press,boolean selected){
            super(x,y,w,h,Component.empty(),press,Button.DEFAULT_NARRATION);
            this.colorIndex=colorIndex;this.selected=selected;
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float pt){
            int inset=selected||isHoveredOrFocused()?1:3;
            g.fill(getX(),getY(),getX()+width,getY()+height,0xCC101018);
            int color=HelperColors.colorAt(colorIndex);
            g.fill(getX()+inset,getY()+inset,getX()+width-inset,getY()+height-inset,color);
            if(selected||isHoveredOrFocused()){
                int border=selected?0xFFFFFFFF:0xFFE0E0E0;
                g.fill(getX(),getY(),getX()+width,getY()+1,border);
                g.fill(getX(),getY()+height-1,getX()+width,getY()+height,border);
                g.fill(getX(),getY(),getX()+1,getY()+height,border);
                g.fill(getX()+width-1,getY(),getX()+width,getY()+height,border);
            }
        }
    }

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
            var font=Minecraft.getInstance().font;
            float textScale=Math.min(1.0F,(width-8.0F)/Math.max(1,font.width(getMessage())));
            g.pose().pushPose();
            g.pose().translate(getX()+width/2.0F,getY()+height/2.0F,0);
            g.pose().scale(textScale,textScale,1.0F);
            g.drawCenteredString(font,getMessage(),0,-4,c);
            g.pose().popPose();
        }
    }
}
