package ru.minecrafthelper;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;
import java.util.Set;

public final class HelperNetwork {
    private static final String VERSION = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MinecraftHelper.MOD_ID,"main"), () -> VERSION, VERSION::equals, VERSION::equals);
    private HelperNetwork() {}
    public static void register() {
        CHANNEL.messageBuilder(LocateStructure.class,0,NetworkDirection.PLAY_TO_SERVER).encoder(LocateStructure::encode).decoder(LocateStructure::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
        CHANNEL.messageBuilder(StructureResult.class,1,NetworkDirection.PLAY_TO_CLIENT).encoder(StructureResult::encode).decoder(StructureResult::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
        CHANNEL.messageBuilder(ReturnToDeath.class,2,NetworkDirection.PLAY_TO_SERVER).encoder(ReturnToDeath::encode).decoder(ReturnToDeath::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
    }
    public static void locateStructure(String id, String label) { CHANNEL.sendToServer(new LocateStructure(id,label)); }
    public static void returnToDeath() { CHANNEL.sendToServer(new ReturnToDeath()); }

    public static class ReturnToDeath {
        public ReturnToDeath() {}
        public ReturnToDeath(FriendlyByteBuf b) {}
        public void encode(FriendlyByteBuf b) {}
        public void handle(Supplier<NetworkEvent.Context> ctx){ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) DeathReturnService.returnPlayer(player);
        });ctx.get().setPacketHandled(true);}
    }
    public static class LocateStructure {
        private final String structureId, label;
        public LocateStructure(String id,String name){structureId=id;label=name;}
        public LocateStructure(FriendlyByteBuf b){structureId=b.readUtf(128);label=b.readUtf(64);}
        public void encode(FriendlyByteBuf b){b.writeUtf(structureId,128);b.writeUtf(label,64);}
        public void handle(Supplier<NetworkEvent.Context> ctx){ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if(player == null) return;
            Set<String> allowed = Set.of("minecraft:village_plains","minecraft:stronghold","minecraft:bastion_remnant","minecraft:ancient_city","minecraft:mansion","minecraft:desert_pyramid","minecraft:jungle_pyramid","minecraft:ocean_monument","minecraft:ruined_portal","minecraft:fortress","minecraft:end_city");
            if (!allowed.contains(structureId)) return;
            boolean netherStructure = structureId.equals("minecraft:bastion_remnant") || structureId.equals("minecraft:fortress");
            boolean endStructure = structureId.equals("minecraft:end_city");
            boolean correctDimension = netherStructure ? player.level().dimension() == net.minecraft.world.level.Level.NETHER
                    : endStructure ? player.level().dimension() == net.minecraft.world.level.Level.END
                    : player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD;
            if (!correctDimension) {
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new StructureResult(label, player.level().dimension().location().toString(), false, 0, 0, 0));
                return;
            }
            var data = player.getPersistentData();
            long now = player.level().getGameTime();
            if (now - data.getLong("MinecraftHelperLastLocateTick") < 20) return;
            data.putLong("MinecraftHelperLastLocateTick", now);
            var level = player.serverLevel();
            var key = new ResourceLocation(structureId);
            var structureKey = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, key);
            var registry = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = registry.getHolder(structureKey);
            if (holder.isEmpty()) { sendResult(player,label,false,0,0,0); return; }
            var origin = player.blockPosition();
            var mh = data.getCompound("MinecraftHelper");
            boolean another = structureId.equals(mh.getString("lastStructureId")) && mh.contains("lastStructureX");
            if (another) {
                int ox=mh.getInt("lastStructureX"), oy=mh.getInt("lastStructureY"), oz=mh.getInt("lastStructureZ");
                double d2=player.distanceToSqr(ox+0.5,oy+0.5,oz+0.5);
                if (d2 <= 30.0*30.0) origin = new net.minecraft.core.BlockPos(ox+48,oy,oz+48);
                else another=false;
            }
            var found = level.getChunkSource().getGenerator().findNearestMapStructure(level,
                    net.minecraft.core.HolderSet.direct(holder.get()), origin, 100, another);
            if (found != null) {
                var pos=found.getFirst();
                mh.putString("lastStructureId",structureId); mh.putInt("lastStructureX",pos.getX()); mh.putInt("lastStructureY",pos.getY()); mh.putInt("lastStructureZ",pos.getZ());
                data.put("MinecraftHelper",mh);
                sendResult(player,label,true,pos.getX(),pos.getY(),pos.getZ());
            } else sendResult(player,label,false,0,0,0);
        });ctx.get().setPacketHandled(true);}
        private static void sendResult(ServerPlayer p,String l,boolean f,int x,int y,int z){
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> p),new StructureResult(l,p.level().dimension().location().toString(),f,x,y,z));
        }
    }
    public static class StructureResult {
        private final String label, dimension; private final boolean found; private final int x,y,z;
        public StructureResult(String l,String d,boolean f,int px,int py,int pz){label=l;dimension=d;found=f;x=px;y=py;z=pz;}
        public StructureResult(FriendlyByteBuf b){label=b.readUtf(64);dimension=b.readUtf(128);found=b.readBoolean();x=b.readInt();y=b.readInt();z=b.readInt();}
        public void encode(FriendlyByteBuf b){b.writeUtf(label,64);b.writeUtf(dimension,128);b.writeBoolean(found);b.writeInt(x);b.writeInt(y);b.writeInt(z);}
        public void handle(Supplier<NetworkEvent.Context> ctx){ctx.get().enqueueWork(() ->
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> ru.minecrafthelper.client.ClientPacketHandler.structureResult(label,dimension,found,x,y,z))
        );ctx.get().setPacketHandled(true);}
    }
}
