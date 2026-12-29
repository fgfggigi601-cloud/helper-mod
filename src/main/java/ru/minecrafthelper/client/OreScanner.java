package ru.minecrafthelper.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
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

/** Scans a large cube around the player, limited to already-loaded chunks. */
@Mod.EventBusSubscriber(modid = "minecrafthelper", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class OreScanner {
    private static final int HORIZONTAL_RADIUS = 32;
    private static final int VERTICAL_RADIUS = 16;
    private static final int MAX_MARKERS = 500;
    private static final List<BlockPos> FOUND = new ArrayList<>();
    private static List<Block> targets = List.of();
    private static String targetName = "";
    private static int ticks;
    private OreScanner() {}
    public static void start(String name, Block... blocks) { targetName=name; targets=List.of(blocks); FOUND.clear(); ticks=0; scan(); }
    public static void stop() { targets=List.of(); FOUND.clear(); targetName=""; }
    public static boolean isActive() { return !targets.isEmpty(); }
    public static String getTargetName() { return targetName; }
    public static int getFoundCount() { return FOUND.size(); }
    @SubscribeEvent public static void onClientTick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || !isActive()) return;
        if(++ticks>=40){ticks=0;scan();}
    }
    private static void scan() {
        Minecraft mc=Minecraft.getInstance(); if(mc.level==null||mc.player==null||targets.isEmpty())return;
        BlockPos origin=mc.player.blockPosition(); List<BlockPos> next=new ArrayList<>();
        int minY=Math.max(mc.level.getMinBuildHeight(),origin.getY()-VERTICAL_RADIUS);
        int maxY=Math.min(mc.level.getMaxBuildHeight()-1,origin.getY()+VERTICAL_RADIUS);
        for(int x=-HORIZONTAL_RADIUS;x<=HORIZONTAL_RADIUS;x++) for(int z=-HORIZONTAL_RADIUS;z<=HORIZONTAL_RADIUS;z++) {
            int wx=origin.getX()+x, wz=origin.getZ()+z;
            if(!mc.level.hasChunkAt(new BlockPos(wx,origin.getY(),wz))) continue;
            for(int y=minY;y<=maxY;y++) {
                BlockPos pos=new BlockPos(wx,y,wz);
                Block block=mc.level.getBlockState(pos).getBlock();
                if(targets.contains(block)) next.add(pos.immutable());
            }
        }
        next.sort(Comparator.comparingDouble(origin::distSqr));
        FOUND.clear(); FOUND.addAll(next.subList(0,Math.min(MAX_MARKERS,next.size())));
    }
    @SubscribeEvent public static void renderMarkers(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||FOUND.isEmpty())return;
        Minecraft mc=Minecraft.getInstance(); if(mc.level==null||mc.player==null)return;
        PoseStack pose=event.getPoseStack(); var camera=event.getCamera().getPosition();
        pose.pushPose(); pose.translate(-camera.x,-camera.y,-camera.z);
        var buffers=mc.renderBuffers().bufferSource();
        var lineType=HelperRenderTypes.linesNoDepth();
        VertexConsumer lines=buffers.getBuffer(lineType);
        float r=HelperColors.red(),g=HelperColors.green(),b=HelperColors.blue();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        for(BlockPos pos:FOUND) LevelRenderer.renderLineBox(pose,lines,new AABB(pos).inflate(0.015),r,g,b,1.0F);
        buffers.endBatch(lineType);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        pose.popPose();
    }
    public static void selectCommonOre(String id) {
        switch(id) {
            case "coal" -> start("Уголь",Blocks.COAL_ORE,Blocks.DEEPSLATE_COAL_ORE);
            case "iron" -> start("Железо",Blocks.IRON_ORE,Blocks.DEEPSLATE_IRON_ORE);
            case "gold" -> start("Золото",Blocks.GOLD_ORE,Blocks.DEEPSLATE_GOLD_ORE,Blocks.NETHER_GOLD_ORE);
            case "copper" -> start("Медь",Blocks.COPPER_ORE,Blocks.DEEPSLATE_COPPER_ORE);
            case "lapis" -> start("Лазурит",Blocks.LAPIS_ORE,Blocks.DEEPSLATE_LAPIS_ORE);
            case "redstone" -> start("Редстоун",Blocks.REDSTONE_ORE,Blocks.DEEPSLATE_REDSTONE_ORE);
            case "diamond" -> start("Алмаз",Blocks.DIAMOND_ORE,Blocks.DEEPSLATE_DIAMOND_ORE);
            case "emerald" -> start("Изумруд",Blocks.EMERALD_ORE,Blocks.DEEPSLATE_EMERALD_ORE);
            case "quartz" -> start("Кварц Нижнего мира",Blocks.NETHER_QUARTZ_ORE);
            case "debris" -> start("Древние обломки",Blocks.ANCIENT_DEBRIS);
        }
    }
}
