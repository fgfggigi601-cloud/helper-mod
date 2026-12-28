package ru.minecrafthelper.client;

/** Shared accent palette for the helper UI, ore outlines and navigation HUD. */
public final class HelperColors {
    private static final int[] COLORS = {0xFF35D6C0,0xFF55A7FF,0xFFB36BFF,0xFFFF5F86,0xFFFFB347,0xFF7BE36A,0xFFFFFFFF};
    private static final String[] NAMES = {"Бирюзовый","Синий","Фиолетовый","Розовый","Оранжевый","Зелёный","Белый"};
    private static int selected = 0;
    private HelperColors() {}
    public static void next() { selected = (selected + 1) % COLORS.length; }
    public static void select(int index) { if (index >= 0 && index < COLORS.length) selected = index; }
    public static int count() { return COLORS.length; }
    public static int colorAt(int index) { return COLORS[index]; }
    public static String nameAt(int index) { return NAMES[index]; }
    public static int color() { return COLORS[selected]; }
    public static String name() { return NAMES[selected]; }
    public static float red() { return ((color() >> 16) & 255) / 255.0F; }
    public static float green() { return ((color() >> 8) & 255) / 255.0F; }
    public static float blue() { return (color() & 255) / 255.0F; }
}
