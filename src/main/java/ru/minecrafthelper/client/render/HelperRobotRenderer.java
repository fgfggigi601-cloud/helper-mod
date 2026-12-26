package ru.minecrafthelper.client.render;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import ru.minecrafthelper.MinecraftHelper;
import ru.minecrafthelper.client.model.HelperRobotModel;
import ru.minecrafthelper.entity.HelperRobotEntity;

public class HelperRobotRenderer extends MobRenderer<HelperRobotEntity, HelperRobotModel> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(MinecraftHelper.MOD_ID, "textures/entity/helper_robot.png");
    public HelperRobotRenderer(EntityRendererProvider.Context context) {
        super(context, new HelperRobotModel(context.bakeLayer(HelperRobotModel.LAYER)), 0.35F);
    }
    @Override public ResourceLocation getTextureLocation(HelperRobotEntity entity) { return TEXTURE; }
}
