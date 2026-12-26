package ru.minecrafthelper.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Client-side ore locator. It scans only already-loaded blocks around the player. */
@Mod.EventBusSubscriber(modid = "minecrafthelper", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class OreScanner {
    private static final int HORIZONTAL_RADIUS = 12;
    private static final int VERTICAL_RADIUS = 8;
    private static final int MAX_MARKERS = 160;
    private static final List<BlockPos> FOUND = new ArrayList<>();
    private static List<Block> targets = List.of();
    private static String targetName = "";
    private static int ticks;

    private OreScanner() {}

    public static void start(String name, Block... blocks) {
        targetName = name;
        targets = List.of(blocks);
        FOUND.clear();
        ticks = 0;
        scan();
    }

    public static void stop() {
        targets = List.of();
        FOUND.clear();
        targetName = "";
    }

    public static boolean isActive() { return !targets.isEmpty(); }
    public static String getTargetName() { return targetName; }
    public static int getFoundCount() { return FOUND.size(); }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !isActive()) return;
        if (++ticks >= 20) {
            ticks = 0;
            scan();
        }
    }

    private static void scan() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || targets.isEmpty()) return;
        BlockPos origin = mc.player.blockPosition();
        List<BlockPos> next = new ArrayList<>();
        int minY = Math.max(mc.level.getMinBuildHeight(), origin.getY() - VERTICAL_RADIUS);
        int maxY = Math.min(mc.level.getMaxBuildHeight() - 1, origin.getY() + VERTICAL_RADIUS);
        for (int x = -HORIZONTAL_RADIUS; x <= HORIZONTAL_RADIUS; x++) {
            for (int z = -HORIZONTAL_RADIUS; z <= HORIZONTAL_RADIUS; z++) {
                for (int y = minY; y <= maxY; y++) {
                    BlockPos pos = origin.offset(x, y - origin.getY(), z);
                    if (!mc.level.hasChunkAt(pos)) continue;
                    Block stateBlock = mc.level.getBlockState(pos).getBlock();
                    if (targets.contains(stateBlock)) {
                        next.add(pos.immutable());
                    }
                }
            }
        }
        next.sort(Comparator.comparingDouble(origin::distSqr));
        FOUND.clear();
        FOUND.addAll(next.subList(0, Math.min(MAX_MARKERS, next.size())));
    }

    @SubscribeEvent
    public static void renderMarkers(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || FOUND.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        PoseStack pose = event.getPoseStack();
        var camera = event.getCamera().getPosition();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        var buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        RenderSystem.disableDepthTest();
        RenderSystem.setShaderColor(0.25F, 0.95F, 1.0F, 1.0F);
        for (BlockPos pos : FOUND) {
            LevelRenderer.renderLineBox(pose, lines,
                    new net.minecraft.world.phys.AABB(pos).inflate(0.015),
                    0.25F, 0.95F, 1.0F, 0.95F);
        }
        buffers.endBatch(RenderType.lines());
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.enableDepthTest();
        pose.popPose();
    }

    public static void selectCommonOre(String id) {
        switch (id) {
            case "coal" -> start("Уголь", Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE);
            case "iron" -> start("Железо", Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE);
            case "gold" -> start("Золото", Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.NETHER_GOLD_ORE);
            case "copper" -> start("Медь", Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE);
            case "lapis" -> start("Лазурит", Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE);
            case "redstone" -> start("Редстоун", Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE);
            case "diamond" -> start("Алмаз", Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE);
            case "emerald" -> start("Изумруд", Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE);
            case "quartz" -> start("Кварц Нижнего мира", Blocks.NETHER_QUARTZ_ORE);
            case "debris" -> start("Древние обломки", Blocks.ANCIENT_DEBRIS);
        }
    }
}
