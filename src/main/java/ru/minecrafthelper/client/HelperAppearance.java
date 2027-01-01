package ru.minecrafthelper.client;

import net.minecraft.client.Minecraft;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class HelperAppearance {
    private static final String[] FILLS = {
        "По умолчанию", "Графит", "Сумерки", "Глубокий океан",
        "Лес", "Бордовый", "Светлый лёд", "Аметист"
    };
    private static final String[] TEMPLATES = {
        "Классический", "Камуфляж", "Водный", "Снежный", "Адский",
        "Радужный", "Лесной", "Космический", "Неоновый"
    };
    private static int fillIndex, templateIndex;
    private static boolean loaded;

    private HelperAppearance() {}
    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("minecrafthelper-appearance.txt");
    }
    public static void load() {
        if (loaded) return;
        loaded = true;
        try {
            Path p = file();
            if (!Files.exists(p)) return;
            String[] v = Files.readString(p, StandardCharsets.UTF_8).trim().split(",");
            if (v.length >= 3) {
                HelperColors.selectInternal(Integer.parseInt(v[0]));
                fillIndex = clamp(Integer.parseInt(v[1]), 0, FILLS.length - 1);
                templateIndex = clamp(Integer.parseInt(v[2]), 0, TEMPLATES.length - 1);
            }
        } catch (Exception ignored) {}
    }
    public static void save() {
        try {
            Path p = file();
            Files.createDirectories(p.getParent());
            Files.writeString(p, HelperColors.selectedIndex()+","+fillIndex+","+templateIndex, StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
    }
    private static int clamp(int v,int min,int max){return Math.max(min,Math.min(max,v));}
    public static int fillCount(){return FILLS.length;}
    public static String fillName(int i){return FILLS[i];}
    public static int fillIndex(){load();return fillIndex;}
    public static void selectFill(int i){load();if(i>=0&&i<FILLS.length){fillIndex=i;save();}}
    public static int templateCount(){return TEMPLATES.length;}
    public static String templateName(int i){return TEMPLATES[i];}
    public static int templateIndex(){load();return templateIndex;}
    public static void selectTemplate(int i){load();if(i>=0&&i<TEMPLATES.length){templateIndex=i;save();}}
    public static int fillColor(){
        load();
        // Background palette is independent from the button accent palette.
        // Low alpha keeps the game world visible and lets controls stand out.
        switch(fillIndex){
            case 1:return 0x501B2028; case 2:return 0x50252038;
            case 3:return 0x50103040; case 4:return 0x501D3024;
            case 5:return 0x50361822; case 6:return 0x50B9D5E8;
            case 7:return 0x502C1D42; default:return 0x481A1A22;
        }
    }
    public static int templatePrimary(){
        load();
        switch(templateIndex){
            case 1:return 0xFF526B35; case 2:return 0xFF35B9D0;
            case 3:return 0xFFE5F5FF; case 4:return 0xFFFF542E;
            case 5:return 0xFFFF55CC; case 6:return 0xFF75A85A;
            case 7:return 0xFF9B7CFF; case 8:return 0xFF39F5E5;
            default:return HelperColors.color();
        }
    }
}
