package ru.minecrafthelper.client.model;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import ru.minecrafthelper.MinecraftHelper;
import ru.minecrafthelper.entity.HelperRobotEntity;

public class HelperRobotModel extends HierarchicalModel<HelperRobotEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(MinecraftHelper.MOD_ID, "helper_robot"), "main");
    private final ModelPart root, body, head, leftArm, rightArm, leftLeg, rightLeg, antenna;

    public HelperRobotModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body"); head = root.getChild("head");
        leftArm = root.getChild("left_arm"); rightArm = root.getChild("right_arm");
        leftLeg = root.getChild("left_leg"); rightLeg = root.getChild("right_leg");
        antenna = head.getChild("antenna");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0,0).addBox(-4,-6,-2,8,8,4)
                .texOffs(0,13).addBox(-3,-5,-3,6,6,1), PartPose.offset(0,12,0));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(24,0).addBox(-3.5F,-7,-3,7,6,6)
                .texOffs(24,13).addBox(-2,-5,-3.5F,4,2,1), PartPose.offset(0,5,0));
        head.addOrReplaceChild("antenna", CubeListBuilder.create().texOffs(48,0).addBox(-1,-3,-1,2,3,2)
                .texOffs(48,6).addBox(-1.5F,-4.5F,-1.5F,3,2,3), PartPose.offset(0,-7,0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(0,22).addBox(-1,-1,-1.5F,3,8,3), PartPose.offset(5,8,0));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(12,22).addBox(-2,-1,-1.5F,3,8,3), PartPose.offset(-5,8,0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(24,22).addBox(-1.5F,0,-1.5F,3,5,3), PartPose.offset(2,18,0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(36,22).addBox(-1.5F,0,-1.5F,3,5,3), PartPose.offset(-2,18,0));
        return LayerDefinition.create(mesh,64,64);
    }

    @Override public ModelPart root() { return root; }
    @Override public void setupAnim(HelperRobotEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * ((float)Math.PI / 180F);
        head.xRot = headPitch * ((float)Math.PI / 180F);
        leftLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.2F * limbSwingAmount;
        rightLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float)Math.PI) * 1.2F * limbSwingAmount;
        leftArm.xRot = Mth.cos(limbSwing * 0.6662F + (float)Math.PI) * 0.8F * limbSwingAmount;
        rightArm.xRot = Mth.cos(limbSwing * 0.6662F) * 0.8F * limbSwingAmount;
        antenna.zRot = Mth.sin(ageInTicks * 0.12F) * 0.08F;
    }
}
