package ru.minecrafthelper.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Client-only handlers kept out of the common network class for dedicated-server safety. */
public final class ClientPacketHandler {
    private ClientPacketHandler() {}

    public static void questSync(int zombie, int jump, int craft, boolean zombieClaimed, boolean jumpClaimed, boolean craftClaimed) {
        QuestClientData.update(zombie, jump, craft, zombieClaimed, jumpClaimed, craftClaimed);
        if (Minecraft.getInstance().screen instanceof HelperScreen screen) screen.refreshQuestState();
    }

    public static void structureResult(String label, String dimension, boolean found, int x, int y, int z) {
        if (found) {
            StructureTracker.setTarget(label, dimension, x, y, z);
            if (Minecraft.getInstance().player != null)
                Minecraft.getInstance().player.displayClientMessage(Component.literal("§aНайдена структура «"+label+"» примерно в точке "+x+", "+z+". Стрелка и луч включены."),false);
        } else {
            StructureTracker.notFound(label);
            if (Minecraft.getInstance().player != null)
                Minecraft.getInstance().player.displayClientMessage(Component.literal("§cСтруктура «"+label+"» не найдена в радиусе поиска."),false);
        }
    }
}
