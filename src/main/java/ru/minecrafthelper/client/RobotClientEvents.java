package ru.minecrafthelper.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.minecrafthelper.MinecraftHelper;
import ru.minecrafthelper.client.model.HelperRobotModel;
import ru.minecrafthelper.client.render.HelperRobotRenderer;
import ru.minecrafthelper.entity.ModEntities;

@Mod.EventBusSubscriber(modid = MinecraftHelper.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RobotClientEvents {
    private RobotClientEvents() {}
    @SubscribeEvent public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HelperRobotModel.LAYER, HelperRobotModel::createBodyLayer);
    }
    @SubscribeEvent public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.HELPER_ROBOT.get(), HelperRobotRenderer::new);
    }
}
