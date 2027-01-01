package ru.minecrafthelper.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.ITextComponent;

public class HelperScreen extends Screen {
    private static final ResourceLocation ATLAS = new ResourceLocation("minecrafthelper", "textures/gui/theme_atlas.png");
    private int template = 0;
    private String tab = "Поиск";
    private String page = "root";
    private static final int PANEL_W = 390, PANEL_H = 320;

    public HelperScreen() { super(new StringTextComponent("Minecraft Helper")); }

    @Override
    protected void init() {
        buttons.clear();
        int w = Math.min(PANEL_W, this.width - 20);
        int h = Math.min(PANEL_H, this.height - 20);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;
        addButton(new Button(x + 8, y + 8, 28, 20, new StringTextComponent("✕"), b -> onClose()));
        addButton(new Button(x + 42, y + 8, 90, 20, new StringTextComponent("Поиск"), b -> { tab="Поиск"; page="root"; rebuild(); }));
        addButton(new Button(x + 138, y + 8, 90, 20, new StringTextComponent("Помощь"), b -> { tab="Помощь"; page="root"; rebuild(); }));
        addButton(new Button(x + w - 105, y + 8, 96, 20, new StringTextComponent("Оформление"), b -> { tab="Вид"; page="themes"; rebuild(); }));
        int cy = y + 68;
        if ("Поиск".equals(tab)) {
            addButton(new Button(x + 35, cy, w - 70, 24, new StringTextComponent("Поиск руд"), b -> { page="ores"; rebuild(); }));
            addButton(new Button(x + 35, cy + 34, w - 70, 24, new StringTextComponent("Поиск структур"), b -> {
                page="structures"; rebuild();
            }));
            if ("ores".equals(page)) {
                addButton(new Button(x + 35, cy + 72, w - 70, 24, new StringTextComponent("Остановить подсветку руд"), b -> OreScanner.stop()));
            }
            if ("structures".equals(page)) {
                addButton(new Button(x + 35, cy + 72, w - 70, 24, new StringTextComponent("Навигация структур: выбери структуру в мире"), b -> {}));
            }
        } else if ("Помощь".equals(tab)) {
            addButton(new Button(x + 35, cy, w - 70, 24, new StringTextComponent("Помощь: H — открыть меню"), b -> {}));
            addButton(new Button(x + 35, cy + 34, w - 70, 24, new StringTextComponent("Подсветка руд работает в загруженных чанках"), b -> {}));
        } else {
            for (int i=0;i<9;i++) {
                final int selected=i;
                addButton(new Button(x+18+(i%3)*118,cy+(i/3)*36,112,28,new StringTextComponent(themeName(i)),b->{template=selected;rebuild();}));
            }
        }
    }

    private String themeName(int i) {
        String[] n={"Классический","Камуфляж","Водный","Снежный","Адский","Лесной","Космический","Металлический","Кровавый"};
        return n[i];
    }
    private void rebuild() { init(); }

    @Override
    public void render(MatrixStack matrix, int mouseX, int mouseY, float partialTicks) {
        int w=Math.min(PANEL_W,this.width-20),h=Math.min(PANEL_H,this.height-20);
        int x=(this.width-w)/2,y=(this.height-h)/2;
        fill(matrix,x,y,x+w,y+h,0xB010141C);
        fill(matrix,x,y,x+w,y+2,0xFF35D6C0);
        fill(matrix,x,y+h-2,x+w,y+h,0xFF35D6C0);
        fill(matrix,x,y,x+2,y+h,0xFF35D6C0);
        fill(matrix,x+w-2,y,x+w,y+h,0xFF35D6C0);
        if(template>0) {
            int u=(template%3)*418, v=(template/3)*418;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F,1.0F,1.0F,template==8?0.25F:0.15F);
            this.minecraft.getTextureManager().bindTexture(ATLAS);
            blit(matrix,x+2,y+2,w-4,h-4,u,v,418,418,1254,1254);
            RenderSystem.color4f(1,1,1,1);
        }
        drawCenteredString(matrix,this.font,"Minecraft Helper",this.width/2,y+40,0xFFFFFFFF);
        super.render(matrix,mouseX,mouseY,partialTicks);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { this.minecraft.displayGuiScreen(null); }
}
