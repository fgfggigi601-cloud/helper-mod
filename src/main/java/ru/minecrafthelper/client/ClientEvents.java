package ru.minecrafthelper.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "minecrafthelper", value = Dist.CLIENT)
public class ClientEvents {
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        while (ClientSetup.OPEN_MENU.consumeClick()) {
            if (mc.screen instanceof HelperScreen) {
                mc.setScreen(null);
                Panel3DRenderer.setLocalOpen(false);
                ru.minecrafthelper.HelperNetwork.setPanelOpen(false);
            } else if (mc.screen == null) {
                mc.setScreen(new HelperScreen());
                Panel3DRenderer.setLocalOpen(true);
                ru.minecrafthelper.HelperNetwork.setPanelOpen(true);
            }
        }
    }
}
