package ru.minecrafthelper;

import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

public class CommonEvents {
    @SubscribeEvent public void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer dead) DeathReturnService.recordDeath(dead);
    }
    @SubscribeEvent public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && p.getPersistentData().getCompound("MinecraftHelper").getBoolean("deathPending"))
            p.sendSystemMessage(Component.literal("§eMinecraft Helper: место гибели сохранено. Открой H → Помощь, чтобы вернуться."));
    }
    @SubscribeEvent public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.level().getGameTime() % 10 == 0) HelperNetwork.tryAutoAdvanceStructure(player);
    }
    @SubscribeEvent public void onClone(PlayerEvent.Clone event) {
        var oldData = event.getOriginal().getPersistentData();
        if (oldData.contains("MinecraftHelper"))
            event.getEntity().getPersistentData().put("MinecraftHelper", oldData.getCompound("MinecraftHelper").copy());
    }
}
