package ru.minecrafthelper.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.api.distmarker.Dist;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Mod.EventBusSubscriber(modid="minecrafthelper", value=Dist.CLIENT)
public final class OreScanner {
    private static final List<BlockPos> FOUND = new ArrayList<BlockPos>();
    private static final List<Block> TARGETS = Arrays.asList(
        Blocks.COAL_ORE, Blocks.IRON_ORE, Blocks.GOLD_ORE, Blocks.LAPIS_ORE,
        Blocks.REDSTONE_ORE, Blocks.DIAMOND_ORE, Blocks.EMERALD_ORE,
        Blocks.NETHER_QUARTZ_ORE, Blocks.NETHER_GOLD_ORE, Blocks.ANCIENT_DEBRIS
    );
    private static boolean active;
    private static int ticks;
    private OreScanner() {}

    public static void start() { active=true; ticks=0; scan(Minecraft.getInstance()); }
    public static void stop() { active=false; FOUND.clear(); }
    public static boolean active() { return active; }

    public static void tick(Minecraft mc) {
        if (!active || mc.world==null || mc.player==null) return;
        if (++ticks>=40) { ticks=0; scan(mc); }
    }

    private static void scan(Minecraft mc) {
        if (mc.world==null || mc.player==null) return;
        BlockPos origin=mc.player.getPosition();
        List<BlockPos> next=new ArrayList<BlockPos>();
        int radius=24;
        int minY=Math.max(0,origin.getY()-16), maxY=Math.min(255,origin.getY()+16);
        for(int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++) {
            BlockPos column=origin.add(x,0,z);
            if(!mc.world.isBlockLoaded(column)) continue;
            for(int y=minY;y<=maxY;y++) {
                BlockPos pos=new BlockPos(origin.getX()+x,y,origin.getZ()+z);
                if(TARGETS.contains(mc.world.getBlockState(pos).getBlock())) next.add(pos.toImmutable());
            }
        }
        FOUND.clear();
        if(next.size()>3000) next=next.subList(0,3000);
        FOUND.addAll(next);
    }

    @SubscribeEvent
    public static void render(RenderWorldLastEvent event) {
        if(!active || FOUND.isEmpty()) return;
        Minecraft mc=Minecraft.getInstance();
        if(mc.world==null || mc.player==null) return;
        MatrixStack matrix=event.getMatrixStack();
        double cx=mc.getRenderManager().info.getProjectedView().x;
        double cy=mc.getRenderManager().info.getProjectedView().y;
        double cz=mc.getRenderManager().info.getProjectedView().z;
        matrix.push();
        matrix.translate(-cx,-cy,-cz);
        IRenderTypeBuffer.Impl buffers=mc.getRenderTypeBuffers().getBufferSource();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        for(BlockPos pos:FOUND) {
            AxisAlignedBB box=new AxisAlignedBB(pos).grow(0.002D);
            WorldRenderer.drawBoundingBox(matrix,buffers.getBuffer(RenderType.getLines()),box,0.2F,0.9F,0.8F,0.95F);
        }
        buffers.finish(RenderType.getLines());
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        matrix.pop();
    }
}
