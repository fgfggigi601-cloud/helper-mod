package ru.minecrafthelper.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class ClientPacketHandler {
    private ClientPacketHandler() {}
    public static void panelState(java.util.UUID playerId, boolean open) {
        Panel3DRenderer.setRemoteOpen(playerId, open);
    }
    public static void structureResult(String label,String dimension,boolean found,int x,int y,int z){
        Minecraft mc=Minecraft.getInstance();if(mc.player==null)return;
        if(found){
            boolean another=StructureTracker.isSameTargetNear(label);
            StructureTracker.setTarget(label,dimension,x,y,z);
            String prefix=another?"Найдена другая ":"Найдена ";
            mc.player.displayClientMessage(Component.literal("§a"+prefix+label+" на "+x+" "+y+" "+z),false);
        }else{
            StructureTracker.notFound(label);
            mc.player.displayClientMessage(Component.literal("§cНе найдена "+label),false);
        }
    }
}
