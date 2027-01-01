package ru.minecrafthelper.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** First-person camera easing plus the Helper logo above players with the menu open. */
@Mod.EventBusSubscriber(modid = "minecrafthelper", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Panel3DRenderer {
    private static final ResourceLocation LOGO =
            new ResourceLocation("minecrafthelper", "textures/gui/helper_logo.png");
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
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.getCameraType().isFirstPerson() && (localOpen || cameraPitchOffset > 0.01F)) {
            event.setPitch(event.getPitch() + cameraPitchOffset);
        }
    }

    /** Other clients receive this state through the existing PanelState packet. */
    public static void setRemoteOpen(UUID id, boolean open) {
        if (open) REMOTE_OPEN.put(id, true);
        else REMOTE_OPEN.remove(id);
    }

    /**
     * The local player model is not rendered in first person, so a player-head
     * RenderPlayerEvent can never display the logo for the local player there.
     * Show the same logo as a small marker at the top-center of the first-person
     * view while the menu is open. Other players still see the world-space logo.
     */
    @SubscribeEvent
    public static void renderLocalFirstPersonLogo(RenderGuiOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!localOpen || mc.player == null || mc.level == null
                || !mc.options.getCameraType().isFirstPerson()) return;

        int x = (event.getWindow().getGuiScaledWidth() - 42) / 2;
        int y = 8;
        event.getGuiGraphics().blit(LOGO, x, y, 0, 0, 42, 42, 256, 256);
    }

    @SubscribeEvent
    public static void renderLogoAbovePlayer(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        boolean shouldShow = player == mc.player
                ? localOpen
                : REMOTE_OPEN.getOrDefault(player.getUUID(), false);
        if (!shouldShow) return;

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0.0D, player.getBbHeight() + 0.42D, 0.0D);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());

        float halfWidth = 0.38F;
        float height = 0.38F;
        MultiBufferSource buffers = event.getMultiBufferSource();
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(LOGO));
        PoseStack.Pose last = pose.last();

        out.vertex(last.pose(), -halfWidth, 0.0F, 0.0F).color(255,255,255,255)
                .uv(0.0F,1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0x00F000F0)
                .normal(last.normal(),0.0F,1.0F,0.0F).endVertex();
        out.vertex(last.pose(), halfWidth, 0.0F, 0.0F).color(255,255,255,255)
                .uv(1.0F,1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0x00F000F0)
                .normal(last.normal(),0.0F,1.0F,0.0F).endVertex();
        out.vertex(last.pose(), halfWidth, height, 0.0F).color(255,255,255,255)
                .uv(1.0F,0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0x00F000F0)
                .normal(last.normal(),0.0F,1.0F,0.0F).endVertex();
        out.vertex(last.pose(), -halfWidth, height, 0.0F).color(255,255,255,255)
                .uv(0.0F,0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0x00F000F0)
                .normal(last.normal(),0.0F,1.0F,0.0F).endVertex();

        pose.popPose();
    }
}
