package ru.minecrafthelper;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.network.chat.Component;

public class CommonEvents {
    private static final String WAS_GROUNDED = "mhWasGrounded";
    @SubscribeEvent public void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer dead) {
            DeathReturnService.recordDeath(dead);
            for (var robot : dead.serverLevel().getEntitiesOfClass(ru.minecrafthelper.entity.HelperRobotEntity.class,
                    dead.getBoundingBox().inflate(128), r -> r.getOwner() == dead)) robot.returnToOwnerSpawn(dead);
        }
        if (event.getEntity() instanceof Zombie) {
            var killer = event.getSource().getEntity();
            if (killer instanceof ServerPlayer p) QuestData.add(p,"zombie",1,1,"Убей 1 зомби");
            else if (killer instanceof Projectile projectile && projectile.getOwner() instanceof ServerPlayer p)
                QuestData.add(p,"zombie",1,1,"Убей 1 зомби");
        }
    }
    @SubscribeEvent public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            for (var robot : p.serverLevel().getEntitiesOfClass(ru.minecrafthelper.entity.HelperRobotEntity.class,
                    p.getBoundingBox().inflate(128), r -> r.getOwner() == p)) robot.waitForOwnerAgain();
            if (p.getPersistentData().getCompound("MinecraftHelper").getBoolean("deathPending"))
                p.sendSystemMessage(Component.literal("§eMinecraft Helper: место гибели сохранено. Открой H → Помощь, чтобы вернуться в безопасную точку."));
        }
    }
    @SubscribeEvent public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        boolean grounded=p.onGround();
        boolean was=p.getPersistentData().getBoolean(WAS_GROUNDED);
        if(was && !grounded && p.getDeltaMovement().y>0.08) QuestData.add(p,"jump",1,10,"Прыгни 10 раз");
        p.getPersistentData().putBoolean(WAS_GROUNDED,grounded);
    }
    @SubscribeEvent public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) HelperNetwork.sync(p);
    }
    @SubscribeEvent public void onClone(PlayerEvent.Clone event) {
        var oldData = event.getOriginal().getPersistentData();
        if (oldData.contains("MinecraftHelper"))
            event.getEntity().getPersistentData().put("MinecraftHelper", oldData.getCompound("MinecraftHelper").copy());
        if (event.getEntity() instanceof ServerPlayer p) HelperNetwork.sync(p);
    }
    @SubscribeEvent public void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if(event.getEntity() instanceof ServerPlayer p && event.getCrafting().getItem().toString().contains("sword"))
            QuestData.add(p,"craft",1,1,"Скрафти меч");
    }
}
