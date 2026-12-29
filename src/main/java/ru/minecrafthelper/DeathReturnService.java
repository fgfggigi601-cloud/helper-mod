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
        if (safe == null) safe = createEmergencyPlatform(destination, death);
        if (safe == null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cНе удалось создать безопасную площадку рядом с местом смерти."));
            return;
        }
        player.teleportTo(destination, safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5,
                Set.of(), player.getYRot(), player.getXRot());
        tag.putBoolean("deathPending", false);
        player.getPersistentData().put("MinecraftHelper", tag);
        var helmet = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET);
        helmet.setDamageValue(helmet.getMaxDamage() / 2);
        player.getInventory().add(helmet);
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aТы возвращён к месту гибели. Выдан кожаный шлем с половиной прочности."));
    }

    private static BlockPos findSafe(ServerLevel level, BlockPos center) {
        // If death happened at/near the surface, search surface positions first and
        // never select a cave or mineshaft below the player just because its Y is lower.
        int deathSurfaceY = level.getHeight(
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                center.getX(), center.getZ());
        boolean diedOnSurface = center.getY() >= deathSurfaceY - 6;

        for (int radius = 0; radius <= 200; radius += 4) {
            int samples = radius == 0 ? 1 : Math.max(12, radius * 2);
            for (int i = 0; i < samples; i++) {
                double angle = (Math.PI * 2.0 * i) / samples;
                int x = center.getX() + (int)Math.round(Math.cos(angle) * radius);
                int z = center.getZ() + (int)Math.round(Math.sin(angle) * radius);

                if (diedOnSurface) {
                    int surfaceY = level.getHeight(
                            net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    if (surfaceY >= level.getMinBuildHeight() + 1
                            && surfaceY < level.getMaxBuildHeight() - 1) {
                        BlockPos surfaceFeet = new BlockPos(x, surfaceY, z);
                        if (isSafe(level, surfaceFeet)) return surfaceFeet;
                    }
                    continue;
                }

                // For underground deaths, prefer the saved elevation, then expand vertically.
                for (int step = 0; step <= 64; step += 4) {
                    int[] offsets = step == 0 ? new int[]{0} : new int[]{step, -step};
                    for (int dy : offsets) {
                        int y = center.getY() + dy;
                        if (y < level.getMinBuildHeight() + 1 || y >= level.getMaxBuildHeight() - 1) continue;
                        BlockPos feet = new BlockPos(x, y, z);
                        if (isSafe(level, feet)) return feet;
                    }
                }
            }
        }
        return null;
    }

    private static BlockPos createEmergencyPlatform(ServerLevel level, BlockPos death) {
        int[][] offsets={{10,0},{-10,0},{0,10},{0,-10},{7,7},{7,-7},{-7,7},{-7,-7}};
        for(int[] offset:offsets){
            int x=death.getX()+offset[0],z=death.getZ()+offset[1];
            int y=level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
            if(y<level.getMinBuildHeight()+2||y>=level.getMaxBuildHeight()-3)continue;
            BlockPos floor=new BlockPos(x,y-1,z);
            if(!level.hasChunkAt(floor.offset(-1,0,-1))||!level.hasChunkAt(floor.offset(1,2,1)))continue;
            boolean clear=true;
            for(int dx=-1;dx<=1&&clear;dx++)for(int dz=-1;dz<=1&&clear;dz++){
                BlockPos cell=floor.offset(dx,1,dz);
                if(!level.getBlockState(cell).getFluidState().isEmpty()||!level.getBlockState(cell.above()).getFluidState().isEmpty()
                        ||!level.getBlockState(cell).isAir()||!level.getBlockState(cell.above()).isAir())clear=false;
            }
            if(!clear)continue;
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)level.setBlockAndUpdate(floor.offset(dx,0,dz),Blocks.DIRT.defaultBlockState());
            return floor.above();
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
