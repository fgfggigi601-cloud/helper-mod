package ru.minecrafthelper.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.client.ClientRegistry;
import net.minecraftforge.event.TickEvent;
import org.lwjgl.glfw.GLFW;

public final class HelperClient {
    private static final KeyBinding OPEN = new KeyBinding(
            "key.minecrafthelper.open", InputMappings.Type.KEYSYM, GLFW.GLFW_KEY_H,
            "key.categories.minecrafthelper");

    private HelperClient() {}

    public static void register() {
        ClientRegistry.registerKeyBinding(OPEN);
    }

    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        while (OPEN.isPressed()) {
            if (mc.currentScreen instanceof HelperScreen) {
                mc.displayGuiScreen(null);
            } else if (mc.currentScreen == null) {
                mc.displayGuiScreen(new HelperScreen());
            }
        }
        OreScanner.tick(mc);
    }
}
