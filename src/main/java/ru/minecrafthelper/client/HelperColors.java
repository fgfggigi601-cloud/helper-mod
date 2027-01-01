package ru.minecrafthelper.client;

public final class HelperColors {
    private static final int[] COLORS = {
        0xFF35D6C0,0xFF55A7FF,0xFFB36BFF,0xFFFF5F86,
        0xFFFFB347,0xFF7BE36A,0xFFFFFFFF,0xFFFF5555,
        0xFFFFE066,0xFF9BFF3B,0xFF35E6E6,0xFFFF55D4,
        0xFFFFD166,0xFF7EC8FF,0xFFFF8066,0xFFC6A0FF
    };
    private static final String[] NAMES = {
        "Бирюзовый","Синий","Фиолетовый","Розовый",
        "Оранжевый","Зелёный","Белый","Красный",
        "Жёлтый","Лаймовый","Аквамарин","Малиновый",
        "Золотой","Небесный","Коралловый","Лавандовый"
    };
    private static int selected;
    private HelperColors(){}
    public static void next(){select((selected+1)%COLORS.length);}
    public static void select(int i){HelperAppearance.load();selectInternal(i);HelperAppearance.save();}
    static void selectInternal(int i){if(i>=0&&i<COLORS.length)selected=i;}
    public static int selectedIndex(){return selected;}
    public static int count(){return COLORS.length;}
    public static int colorAt(int i){return COLORS[i];}
    public static String nameAt(int i){return NAMES[i];}
    public static int color(){HelperAppearance.load();return COLORS[selected];}
    public static String name(){return NAMES[selected];}
    public static float red(){return ((color()>>16)&255)/255.0F;}
    public static float green(){return ((color()>>8)&255)/255.0F;}
    public static float blue(){return (color()&255)/255.0F;}
}
