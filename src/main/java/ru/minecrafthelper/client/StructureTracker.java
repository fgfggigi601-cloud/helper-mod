package ru.minecrafthelper.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "minecrafthelper", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StructureTracker {
    private static BlockPos target;
    private static String label = "";
    private static String dimension = "";
    private static String status = "";

    private StructureTracker() {}
    public static void setTarget(String name, String dimensionId, int x, int y, int z) {
        label = name; dimension = dimensionId; target = new BlockPos(x,y,z); status = "Цель найдена";
    }
    public static void notFound(String name) { target = null; label = name; status = "Не найдено в радиусе поиска"; }
    public static void clear() { target = null; status = "Поиск остановлен"; }
    public static boolean active() { return target != null; }
    public static String status() { return status; }

    @SubscribeEvent
    public static void renderBeam(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || target == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().location().toString().equals(dimension)) return;
        var camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose(); pose.translate(-camera.x,-camera.y,-camera.z);
        var buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        RenderSystem.disableDepthTest();
        int top = mc.level.getMaxBuildHeight();
        AABB beam = new AABB(target.getX()+0.44, target.getY(), target.getZ()+0.44,
                target.getX()+0.56, top, target.getZ()+0.56);
        LevelRenderer.renderLineBox(pose, lines, beam, 1.0F, 0.72F, 0.18F, 0.9F);
        buffers.endBatch(RenderType.lines());
        RenderSystem.enableDepthTest(); pose.popPose();
    }

    @SubscribeEvent
    public static void renderHud(RenderGuiOverlayEvent.Post event) {
        if (target == null || !event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (!mc.level.dimension().location().toString().equals(dimension)) {
            event.getGuiGraphics().drawString(mc.font, "Цель: " + label + " (другое измерение)", 8, 8, 0xFFFFC45C, true);
            return;
        }
        double dx = target.getX() + 0.5 - mc.player.getX();
        double dz = target.getZ() + 0.5 - mc.player.getZ();
        double distance = Math.sqrt(dx*dx + dz*dz);
        double bearing = Math.toDegrees(Math.atan2(-dx, dz));
        double difference = wrapDegrees(bearing - mc.player.getYRot());
        String[] arrows = {"↑","↗","→","↘","↓","↙","←","↖"};
        int index = Math.floorMod((int)Math.round(difference / 45.0), 8);
        String line = arrows[index] + " " + label + " — " + Math.round(distance) + " блоков";
        event.getGuiGraphics().drawString(mc.font, line, 8, 8, 0xFFFFD56B, true);
    }
    private static double wrapDegrees(double value) { value %= 360.0; if (value >= 180) value -= 360; if (value < -180) value += 360; return value; }
}
