package ru.minecrafthelper.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Renders the Helper panel as a perspective object in the 3D world. */
@Mod.EventBusSubscriber(modid = "minecrafthelper", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Panel3DRenderer {
    private static final Map<UUID, Boolean> REMOTE_OPEN = new ConcurrentHashMap<>();
    private static boolean localOpen;
    private static float cameraPitchOffset;

    private Panel3DRenderer() {}
    public static boolean isOpen() { return localOpen; }
    public static void setLocalOpen(boolean open) { localOpen = open; }

    @SubscribeEvent
    public static void smoothCameraTilt(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        float target = localOpen ? 7.0F : 0.0F;
        cameraPitchOffset += (target - cameraPitchOffset) * 0.16F;
        if (Math.abs(target - cameraPitchOffset) < 0.03F) cameraPitchOffset = target;
    }

    @SubscribeEvent
    public static void applyCameraTilt(ViewportEvent.ComputeCameraAngles event) {
        if (localOpen || cameraPitchOffset > 0.01F) event.setPitch(event.getPitch() + cameraPitchOffset);
    }
    public static void setRemoteOpen(UUID id, boolean open) {
        if (open) REMOTE_OPEN.put(id, true); else REMOTE_OPEN.remove(id);
    }

    @SubscribeEvent
    public static void renderWorldPanel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (!localOpen || mc.player == null || mc.level == null) return;
        var camera = event.getCamera();
        var cameraPos = camera.getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        pose.translate(cameraPos.x, cameraPos.y, cameraPos.z);
        pose.mulPose(camera.rotation());
        pose.translate(-0.68, -0.48, -1.65);
        drawPanel(pose, true);
        pose.popPose();
    }

    @SubscribeEvent
    public static void renderHeldPanel(RenderPlayerEvent.Post event) {
        var player = event.getEntity();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || (player == mc.player && mc.options.getCameraType().isFirstPerson())) return;
        boolean open = player == mc.player ? localOpen : REMOTE_OPEN.getOrDefault(player.getUUID(), false);
        if (!open) return;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0.34, 1.12, -0.28);
        pose.mulPose(Axis.YP.rotationDegrees(18.0F));
        pose.mulPose(Axis.XP.rotationDegrees(-18.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(-12.0F));
        pose.translate(-0.27, -0.19, -0.035);
        drawPanel(pose, false);
        pose.popPose();
    }

    private static void drawPanel(PoseStack pose, boolean details) {
        Minecraft mc = Minecraft.getInstance();
        var buffers = mc.renderBuffers().bufferSource();
        RenderType linesType = RenderType.lines();
        VertexConsumer lines = buffers.getBuffer(linesType);
        float r = HelperColors.red(), g = HelperColors.green(), b = HelperColors.blue();
        LevelRenderer.renderLineBox(pose, lines, new AABB(0, 0, -0.035, 1.36, 0.92, 0.035), r, g, b, 0.98F);
        LevelRenderer.renderLineBox(pose, lines, new AABB(0.035, 0.035, -0.045, 1.325, 0.885, -0.045), r, g, b, 0.85F);
        line(pose, lines, 0.06, 0.76, -0.05, 1.30, 0.76, -0.05, r, g, b);
        line(pose, lines, 0.06, 0.63, -0.05, 1.30, 0.63, -0.05, r, g, b);
        line(pose, lines, 0.06, 0.12, -0.05, 1.30, 0.12, -0.05, r, g, b);
        buffers.endBatch(linesType);

        pose.pushPose();
        pose.translate(0.08, 0.79, -0.055);
        pose.scale(0.0105F, -0.0105F, 0.0105F);
        var textType = RenderType.text(mc.font.font);
        mc.font.drawInBatch("Minecraft Helper", 0, 0, HelperColors.color(), false,
                pose.last().pose(), buffers, net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0, 15728880);
        if (details) {
            mc.font.drawInBatch("ПОИСК        ПОМОЩЬ", 0, 17, HelperColors.color(), false,
                    pose.last().pose(), buffers, net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0, 15728880);
            mc.font.drawInBatch("3D-ПАНЕЛЬ", 0, 39, 0xFFEFEFEF, false,
                    pose.last().pose(), buffers, net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0, 15728880);
            mc.font.drawInBatch("Управление: клавиша H", 0, 58, 0xFFB8C5C9, false,
                    pose.last().pose(), buffers, net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0, 15728880);
        } else {
            mc.font.drawInBatch("HELPER", 0, 20, HelperColors.color(), false,
                    pose.last().pose(), buffers, net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0, 15728880);
        }
        buffers.endBatch(textType);
        pose.popPose();
    }

    private static void line(PoseStack pose, VertexConsumer out, double x1, double y1, double z1,
                             double x2, double y2, double z2, float r, float g, float b) {
        out.vertex(pose.last().pose(), (float)x1, (float)y1, (float)z1).color(r, g, b, 1.0F)
                .normal(pose.last().normal(), 0, 1, 0).endVertex();
        out.vertex(pose.last().pose(), (float)x2, (float)y2, (float)z2).color(r, g, b, 1.0F)
                .normal(pose.last().normal(), 0, 1, 0).endVertex();
    }
}
