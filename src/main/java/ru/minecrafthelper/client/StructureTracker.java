package ru.minecrafthelper.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="minecrafthelper",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class StructureTracker {
    private static BlockPos target; private static String label="",dimension="",status="";
    private StructureTracker(){}
    public static boolean isSameTargetNear(String name){
        Minecraft mc=Minecraft.getInstance();
        return target!=null&&label.equals(name)&&mc.player!=null&&mc.level!=null&&mc.level.dimension().location().toString().equals(dimension)
                &&mc.player.distanceToSqr(target.getX()+0.5,target.getY()+0.5,target.getZ()+0.5)<=900.0;
    }
    public static void setTarget(String name,String dim,int x,int y,int z){label=name;dimension=dim;target=new BlockPos(x,y,z);status="Цель найдена";}
    /** Sets a saved player marker as the active navigation target. */
    public static void setMarkerTarget(String name,String dim,int x,int y,int z){
        label=(name==null||name.isBlank())?"Метка":name;
        dimension=dim;target=new BlockPos(x,y,z);status="Метка выбрана";
    }
    public static void notFound(String name){target=null;label=name;status="Не найдено";}
    public static void clear(){target=null;status="Навигация остановлена";}
    public static boolean active(){return target!=null;}
    public static String status(){return status;}
    @SubscribeEvent public static void onClientTick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END||target==null)return;
        Minecraft mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null||!mc.level.dimension().location().toString().equals(dimension))return;
        double dx=mc.player.getX()-(target.getX()+0.5),dz=mc.player.getZ()-(target.getZ()+0.5);
        double horizontalDistanceSquared=dx*dx+dz*dz;
        // A village target is a single destination. Stop its guidance inside 30 blocks;
        // the next manual search chooses between the two nearest village candidates.
        double arrivalRadius = label.equals("Деревня") ? 30.0 : 2.0;
        if(horizontalDistanceSquared<=arrivalRadius*arrivalRadius) clear();
    }
    @SubscribeEvent public static void renderBeam(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||target==null)return;
        Minecraft mc=Minecraft.getInstance();if(mc.level==null||!mc.level.dimension().location().toString().equals(dimension))return;
        var camera=event.getCamera().getPosition();PoseStack pose=event.getPoseStack();pose.pushPose();pose.translate(-camera.x,-camera.y,-camera.z);
        var buffers=mc.renderBuffers().bufferSource();VertexConsumer lines=buffers.getBuffer(RenderType.lines());RenderSystem.disableDepthTest();RenderSystem.depthMask(false);
        LevelRenderer.renderLineBox(pose,lines,new AABB(target.getX()+0.44,target.getY(),target.getZ()+0.44,target.getX()+0.56,mc.level.getMaxBuildHeight(),target.getZ()+0.56),((HelperAppearance.templatePrimary()>>16)&255)/255.0F,((HelperAppearance.templatePrimary()>>8)&255)/255.0F,(HelperAppearance.templatePrimary()&255)/255.0F,0.95F);
        buffers.endBatch(RenderType.lines());RenderSystem.depthMask(true);RenderSystem.enableDepthTest();pose.popPose();
    }
    @SubscribeEvent public static void renderHud(RenderGuiOverlayEvent.Post event){
        if(target==null||!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id()))return;
        Minecraft mc=Minecraft.getInstance();if(mc.player==null||mc.level==null)return;
        if(!mc.level.dimension().location().toString().equals(dimension)){event.getGuiGraphics().drawString(mc.font,"Цель: "+label+" (другое измерение)",8,8,HelperAppearance.templatePrimary(),true);return;}
        double dx=target.getX()+0.5-mc.player.getX(),dy=target.getY()+0.5-mc.player.getY(),dz=target.getZ()+0.5-mc.player.getZ();
        double distance=Math.sqrt(dx*dx+dy*dy+dz*dz);
        double bearing=Math.toDegrees(Math.atan2(-dx,dz));double difference=wrapDegrees(bearing-mc.player.getYRot());
        PoseStack pose=event.getGuiGraphics().pose();pose.pushPose();pose.translate(15,17,0);pose.mulPose(Axis.ZP.rotationDegrees((float)difference));
        event.getGuiGraphics().drawCenteredString(mc.font,"↑",0,-5,HelperAppearance.templatePrimary());pose.popPose();
        event.getGuiGraphics().drawString(mc.font,label+" — "+Math.round(distance)+" блоков",29,8,HelperAppearance.templatePrimary(),true);
    }
    private static double wrapDegrees(double v){v%=360;if(v>=180)v-=360;if(v< -180)v+=360;return v;}
}
