package ru.minecrafthelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/** Optional safe return to the last death location. It never forces a teleport into danger. */
public final class DeathReturnService {
    private DeathReturnService() {}

    public static void recordDeath(ServerPlayer player) {
        var tag = player.getPersistentData().getCompound("MinecraftHelper");
        tag.putBoolean("deathPending", true);
        tag.putDouble("deathX", player.getX());
        tag.putDouble("deathY", player.getY());
        tag.putDouble("deathZ", player.getZ());
        tag.putString("deathDimension", player.level().dimension().location().toString());
        player.getPersistentData().put("MinecraftHelper", tag);
    }

    public static void returnPlayer(ServerPlayer player) {
        var tag = player.getPersistentData().getCompound("MinecraftHelper");
        if (!tag.getBoolean("deathPending")) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§eНет сохранённого места последней смерти."));
            return;
        }
        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION,
                new ResourceLocation(tag.getString("deathDimension")));
        ServerLevel destination = player.getServer().getLevel(dimension);
        if (destination == null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cИзмерение места смерти сейчас недоступно."));
            return;
        }
        BlockPos death = BlockPos.containing(tag.getDouble("deathX"), tag.getDouble("deathY"), tag.getDouble("deathZ"));
        BlockPos safe = findSafe(destination, death);
        if (safe == null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cНе нашёл безопасное место в радиусе 200 блоков. Телепортация отменена."));
            return;
        }
        player.teleportTo(destination, safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5,
                Set.of(), player.getYRot(), player.getXRot());
        tag.putBoolean("deathPending", false);
        player.getPersistentData().put("MinecraftHelper", tag);
        player.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET));
        var sword = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WOODEN_SWORD);
        sword.setDamageValue(sword.getMaxDamage() - 1);
        player.getInventory().add(sword);
        var pickaxe = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WOODEN_PICKAXE);
        pickaxe.setDamageValue(pickaxe.getMaxDamage() - 1);
        player.getInventory().add(pickaxe);
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aТы возвращён к месту гибели. Аварийный набор выдан."));
    }

    private static BlockPos findSafe(ServerLevel level, BlockPos center) {
        for (int radius = 0; radius <= 200; radius += 4) {
            int samples = radius == 0 ? 1 : Math.max(12, radius * 2);
            for (int i = 0; i < samples; i++) {
                double angle = (Math.PI * 2.0 * i) / samples;
                int x = center.getX() + (int)Math.round(Math.cos(angle) * radius);
                int z = center.getZ() + (int)Math.round(Math.sin(angle) * radius);
                for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3}) {
                    BlockPos feet = new BlockPos(x, center.getY() + dy, z);
                    if (isSafe(level, feet)) return feet;
                }
            }
        }
        return null;
    }

    private static boolean isSafe(ServerLevel level, BlockPos feet) {
        BlockPos head = feet.above();
        BlockPos floor = feet.below();
        if (!level.hasChunkAt(feet) || !level.hasChunkAt(head) || !level.hasChunkAt(floor)) return false;
        BlockState floorState = level.getBlockState(floor);
        BlockState feetState = level.getBlockState(feet);
        BlockState headState = level.getBlockState(head);
        if (!floorState.isSolidRender(level, floor) || !feetState.isAir() || !headState.isAir()) return false;
        if (!feetState.getFluidState().isEmpty() || !headState.getFluidState().isEmpty()) return false;
        return !dangerous(floorState) && !dangerous(feetState) && !dangerous(headState);
    }

    private static boolean dangerous(BlockState state) {
        return state.is(Blocks.LAVA) || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)
                || state.is(Blocks.CACTUS) || state.is(Blocks.MAGMA_BLOCK)
                || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)
                || state.is(Blocks.SWEET_BERRY_BUSH);
    }
}
