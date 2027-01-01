package ru.minecrafthelper.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Keeps the smooth first-person camera tilt without drawing the obsolete floating frame. */
@Mod.EventBusSubscriber(modid = "minecrafthelper", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Panel3DRenderer {
    private static boolean localOpen;
    private static float cameraPitchOffset;

    private Panel3DRenderer() {}

    public static boolean isOpen() { return localOpen; }
    public static void setLocalOpen(boolean open) { localOpen = open; }

    /** Smoothly lowers the view while the helper screen is open and restores it on close. */
    @SubscribeEvent
    public static void smoothCameraTilt(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        float target = localOpen ? 7.0F : 0.0F;
        cameraPitchOffset += (target - cameraPitchOffset) * 0.16F;
        if (Math.abs(target - cameraPitchOffset) < 0.03F) cameraPitchOffset = target;
    }

    @SubscribeEvent
    public static void applyCameraTilt(ViewportEvent.ComputeCameraAngles event) {
        if (net.minecraft.client.Minecraft.getInstance().options.getCameraType().isFirstPerson()
                && (localOpen || cameraPitchOffset > 0.01F)) {
            event.setPitch(event.getPitch() + cameraPitchOffset);
        }
    }

    // Kept as a compatibility hook for the existing packet handler. Third-person
    // panels are intentionally disabled: Helper is a first-person-only interface.
    public static void setRemoteOpen(java.util.UUID id, boolean open) { }
}
