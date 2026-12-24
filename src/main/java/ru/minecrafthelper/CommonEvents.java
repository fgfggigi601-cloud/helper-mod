package ru.minecrafthelper;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minimal server-side quest tracker. Progress is per player and in-memory for this starter.
 * Persisting quest state to SavedData/player capabilities is a recommended next step.
 */
public class CommonEvents {
    private static final Map<UUID, Integer> zombieKills = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> jumps = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> questReady = new ConcurrentHashMap<>();

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Zombie && event.getSource().getEntity() instanceof ServerPlayer player) {
            int count = zombieKills.merge(player.getUUID(), 1, Integer::sum);
            if (count >= 1) {
                questReady.put(player.getUUID(), true);
                player.sendSystemMessage(Component.literal("§aMinecraft Helper: задание «Убей зомби» выполнено! Открой меню клавишей H."));
            }
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        if (player.getDeltaMovement().y > 0.08 && player.onGround()) {
            int count = jumps.merge(player.getUUID(), 1, Integer::sum);
            if (count >= 10 && !questReady.getOrDefault(player.getUUID(), false)) {
                questReady.put(player.getUUID(), true);
                player.sendSystemMessage(Component.literal("§aMinecraft Helper: задание «Прыгни 10 раз» выполнено!"));
            }
        }
    }

    public static boolean isQuestReady(Player player) {
        return questReady.getOrDefault(player.getUUID(), false);
    }
}
