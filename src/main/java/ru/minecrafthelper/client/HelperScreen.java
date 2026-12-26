package ru.minecrafthelper.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import ru.minecrafthelper.HelperNetwork;

/** Compact translucent helper panel with three tabs and nested navigation. */
public class HelperScreen extends Screen {
    private String tab="Поиск", page="root", previousTab="Поиск";
    private boolean hasPreviousTab=false;
    public HelperScreen(){super(Component.literal("Minecraft Helper"));}
    @Override protected void init(){ rebuild(); }
    public void refreshQuestState(){ if(tab.equals("Задания")) rebuild(); }
    private void selectTab(String next){ if(!tab.equals(next)){previousTab=tab;hasPreviousTab=true;} tab=next;page="root";rebuild(); }
    private void goBack(){ if(!page.equals("root")){page="root";} else if(hasPreviousTab){tab=previousTab;hasPreviousTab=false;} else {onClose();return;} rebuild(); }
    private void rebuild(){ clearWidgets(); int w=240, left=width/2-w/2, top=height/2-135;
        addRenderableWidget(Button.builder(Component.literal("Поиск"),b->selectTab("Поиск")).bounds(left,top-22,w/3-2,20).build());
        addRenderableWidget(Button.builder(Component.literal("Задания"),b->selectTab("Задания")).bounds(left+w/3,top-22,w/3-2,20).build());
        addRenderableWidget(Button.builder(Component.literal("Помощь"),b->selectTab("Помощь")).bounds(left+2*w/3,top-22,w/3,20).build());
        int y=top+35;
        addRenderableWidget(Button.builder(Component.literal("← Назад"),b->goBack()).bounds(left,y,75,20).build());
        y+=27;
        if(tab.equals("Поиск")){
            if(page.equals("root")){
                addRenderableWidget(Button.builder(Component.literal("Поиск руд"),b->{page="ores";rebuild();}).bounds(left+20,y+5,200,20).build());
                addRenderableWidget(Button.builder(Component.literal("Поиск структур"),b->{page="structures";rebuild();}).bounds(left+20,y+32,200,20).build());
            } else if(page.equals("ores")){
                String[] ores={"Уголь","Железо","Золото","Медь","Лазурит","Редстоун","Алмаз","Изумруд","Кварц Нижнего мира","Древние обломки"};
                String[] ids={"coal","iron","gold","copper","lapis","redstone","diamond","emerald","quartz","debris"};
                for(int i=0;i<ores.length;i++){
                    final String name=ores[i], id=ids[i];
                    addRenderableWidget(Button.builder(Component.literal(name),b->{
                        OreScanner.selectCommonOre(id);
                        Minecraft.getInstance().player.displayClientMessage(Component.literal("§bСканирование: "+name+". Ищу только в уже загруженных чанках рядом с игроком."),false);
                    }).bounds(left+20,y+i*18,200,17).build());
                }
                addRenderableWidget(Button.builder(Component.literal("Остановить сканирование"),b->{OreScanner.stop();Minecraft.getInstance().player.displayClientMessage(Component.literal("§7Сканирование остановлено."),false);}).bounds(left+20,top+252,200,18).build());
            } else {
                String[] structures={"Деревня","Крепость","Бастион","Древний город","Лесной особняк","Храм пустыни","Храм джунглей","Океанический монумент","Разрушенный портал","Крепость Нижнего мира"};
                String[] ids={"minecraft:village_plains","minecraft:stronghold","minecraft:bastion_remnant","minecraft:ancient_city","minecraft:mansion","minecraft:desert_pyramid","minecraft:jungle_pyramid","minecraft:ocean_monument","minecraft:ruined_portal","minecraft:fortress"};
                for(int i=0;i<structures.length;i++){
                    final String name=structures[i], id=ids[i];
                    addRenderableWidget(Button.builder(Component.literal(name),b->{
                        Minecraft.getInstance().player.displayClientMessage(Component.literal("§eИщу структуру «"+name+"» на сервере..."),false);
                        HelperNetwork.locateStructure(id,name);
                    }).bounds(left+20,y+i*18,200,17).build());
                }
                addRenderableWidget(Button.builder(Component.literal("Остановить навигацию"),b->{StructureTracker.clear();Minecraft.getInstance().player.displayClientMessage(Component.literal("§7Навигация остановлена."),false);}).bounds(left+20,top+252,200,18).build());
            }
        } else if(tab.equals("Задания")){
            String[] labels={"Убей 1 зомби","Прыгни 10 раз","Скрафти меч"}; String[] ids={"zombie","jump","craft"};
            for(int i=0;i<labels.length;i++){
                final String id=ids[i];
                String action = ru.minecrafthelper.client.QuestClientData.claimed(id) ? "Получено" : (ru.minecrafthelper.client.QuestClientData.ready(id) ? "Забрать" : "Ещё не выполнено");
                Button claim = Button.builder(Component.literal(action+": "+labels[i]),b->HelperNetwork.claim(id))
                        .bounds(left+12,y+i*29,216,22).build();
                claim.active = ru.minecrafthelper.client.QuestClientData.ready(id);
                addRenderableWidget(claim);
            }
        } else {
            addRenderableWidget(Button.builder(Component.literal("Вызвать робота — 5 алмазов"),b->HelperNetwork.summonRobot()).bounds(left+20,y+5,200,20).build());
            addRenderableWidget(Button.builder(Component.literal("Вкл./выкл. боевую защиту"),b->HelperNetwork.robotCommand("combat")).bounds(left+20,y+32,200,20).build());
            addRenderableWidget(Button.builder(Component.literal("Вкл./выкл. сбор предметов"),b->HelperNetwork.robotCommand("collect")).bounds(left+20,y+59,200,20).build());
            addRenderableWidget(Button.builder(Component.literal("Передать собранные предметы"),b->HelperNetwork.robotCommand("transfer")).bounds(left+20,y+86,200,20).build());
            addRenderableWidget(Button.builder(Component.literal("Вернуться к месту смерти"),b->HelperNetwork.returnToDeath()).bounds(left+20,y+113,200,20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Закрыть"),b->onClose()).bounds(left+70,top+278,100,20).build());
    }
    @Override public void render(GuiGraphics g,int mx,int my,float pt){
        int left=width/2-130, top=height/2-135;
        g.fill(left,top,left+260,top+310,0xD91A1A1A);
        g.fill(left,top,left+260,top+2,0xFF55C8D8);
        g.drawCenteredString(font,"Minecraft Helper",width/2,top+8,0xFFFFFFFF);
        if(tab.equals("Задания")){
            g.drawString(font,"Прогресс заданий:",left+12,top+145,0xFFDDDDDD);
            g.drawString(font,"Зомби: "+QuestClientData.progress("zombie")+"/1",left+12,top+160,0xFFAAAAAA);
            g.drawString(font,"Прыжки: "+QuestClientData.progress("jump")+"/10",left+12,top+172,0xFFAAAAAA);
            g.drawString(font,"Меч: "+QuestClientData.progress("craft")+"/1",left+12,top+184,0xFFAAAAAA);
        } else if(tab.equals("Поиск")) {
            if(page.equals("root")) g.drawString(font,"Выбери категорию поиска",left+12,top+122,0xFFDDDDDD);
        }
        else {
            g.drawString(font,"Следует за владельцем и защищает от монстров.",left+12,top+205,0xFFDDDDDD);
            g.drawString(font,"Сбор предметов включается только по команде.",left+12,top+218,0xFFAAAAAA);
            g.drawString(font,"Добыча блоков/руд пока не подключена.",left+12,top+231,0xFFFFC45C);
        }
        super.render(g,mx,my,pt);
    }
    @Override public boolean isPauseScreen(){return false;}
}
