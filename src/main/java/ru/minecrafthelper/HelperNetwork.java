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
    private static final String VERSION = "3";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MinecraftHelper.MOD_ID,"main"), () -> VERSION, VERSION::equals, VERSION::equals);
    private HelperNetwork() {}
    public static void register() {
        CHANNEL.messageBuilder(LocateStructure.class,0,NetworkDirection.PLAY_TO_SERVER).encoder(LocateStructure::encode).decoder(LocateStructure::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
        CHANNEL.messageBuilder(StructureResult.class,1,NetworkDirection.PLAY_TO_CLIENT).encoder(StructureResult::encode).decoder(StructureResult::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
        CHANNEL.messageBuilder(ReturnToDeath.class,2,NetworkDirection.PLAY_TO_SERVER).encoder(ReturnToDeath::encode).decoder(ReturnToDeath::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
        CHANNEL.messageBuilder(CancelStructure.class,3,NetworkDirection.PLAY_TO_SERVER).encoder(CancelStructure::encode).decoder(CancelStructure::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
    }
    public static void locateStructure(String id, String label) { CHANNEL.sendToServer(new LocateStructure(id,label)); }
    public static void returnToDeath() { CHANNEL.sendToServer(new ReturnToDeath()); }
    public static void cancelStructureSearch() { CHANNEL.sendToServer(new CancelStructure()); }

    public static class CancelStructure {
        public CancelStructure() {}
        public CancelStructure(FriendlyByteBuf b) {}
        public void encode(FriendlyByteBuf b) {}
        public void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null) {
                    var tag = player.getPersistentData().getCompound("MinecraftHelper");
                    tag.putBoolean("autoAdvanceStructure", false);
                    player.getPersistentData().put("MinecraftHelper", tag);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Called from the server player tick to automatically select the next structure at close range. */
    public static void tryAutoAdvanceStructure(ServerPlayer player) {
        var data = player.getPersistentData();
        var tag = data.getCompound("MinecraftHelper");
        if (!tag.getBoolean("autoAdvanceStructure")) return;
        String id = tag.getString("lastStructureId");
        String label = tag.getString("lastStructureLabel");
        String dimension = tag.getString("lastStructureDimension");
        if (id.isEmpty() || label.isEmpty() || !player.level().dimension().location().toString().equals(dimension)) return;
        long now = player.level().getGameTime();
        if (now - tag.getLong("lastAutoAdvanceTick") < 20) return;
        int oldX = tag.getInt("lastStructureX"), oldZ = tag.getInt("lastStructureZ");
        double dx = player.getX() - (oldX + 0.5), dz = player.getZ() - (oldZ + 0.5);
        if (dx * dx + dz * dz > 30.0 * 30.0) return;
        tag.putLong("lastAutoAdvanceTick", now);
        data.put("MinecraftHelper", tag);

        var level = player.serverLevel();
        var structureKey = net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.STRUCTURE, new ResourceLocation(id));
        var registry = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        var holder = registry.getHolder(structureKey);
        if (holder.isEmpty()) return;
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level,
                net.minecraft.core.HolderSet.direct(holder.get()), player.blockPosition(), 100, true);
        if (found == null || (found.getFirst().getX() == oldX && found.getFirst().getZ() == oldZ)) {
            tag.putBoolean("autoAdvanceStructure", false);
            data.put("MinecraftHelper", tag);
            return;
        }
        var pos = found.getFirst();
        if (isSurfaceStructure(id)) {
            int surfaceY = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    pos.getX(), pos.getZ());
            pos = new net.minecraft.core.BlockPos(pos.getX(), surfaceY, pos.getZ());
        }
        tag.putInt("lastStructureX", pos.getX());
        tag.putInt("lastStructureY", pos.getY());
        tag.putInt("lastStructureZ", pos.getZ());
        data.put("MinecraftHelper", tag);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new StructureResult(label, dimension, true, pos.getX(), pos.getY(), pos.getZ()));
    }

    private static boolean isSurfaceStructure(String id) {
        return id.equals("minecraft:village_plains") || id.equals("minecraft:mansion")
                || id.equals("minecraft:desert_pyramid") || id.equals("minecraft:jungle_pyramid")
                || id.equals("minecraft:ocean_monument") || id.equals("minecraft:ruined_portal");
    }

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
                var oldTag = player.getPersistentData().getCompound("MinecraftHelper");
                oldTag.putBoolean("autoAdvanceStructure", false);
                player.getPersistentData().put("MinecraftHelper", oldTag);
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new StructureResult(label, player.level().dimension().location().toString(), false, 0, 0, 0));
                return;
            }
            var data = player.getPersistentData();
            long now = player.level().getGameTime();
            if (now - data.getLong("MinecraftHelperLastLocateTick") < 20) return;
            data.putLong("MinecraftHelperLastLocateTick", now);
            var level = player.serverLevel();
            var mh = data.getCompound("MinecraftHelper");
            var key = new ResourceLocation(structureId);
            var structureKey = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, key);
            var registry = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = registry.getHolder(structureKey);
            if (holder.isEmpty()) {
                mh.putBoolean("autoAdvanceStructure", false);
                data.put("MinecraftHelper", mh);
                sendResult(player,label,false,0,0,0);
                return;
            }
            var origin = player.blockPosition();
            boolean another = structureId.equals(mh.getString("lastStructureId")) && mh.contains("lastStructureX");
            int oldX = mh.getInt("lastStructureX"), oldZ = mh.getInt("lastStructureZ");
            if (another) {
                double dx = player.getX() - (oldX + 0.5);
                double dz = player.getZ() - (oldZ + 0.5);
                // The 30-block re-search trigger is horizontal; elevation is irrelevant.
                another = dx * dx + dz * dz <= 30.0 * 30.0;
            }
            // Search from the player's actual position and ask the generator to skip known starts.
            // The previous arbitrary (+48,+48) offset could point away from the next village.
            var found = level.getChunkSource().getGenerator().findNearestMapStructure(level,
                    net.minecraft.core.HolderSet.direct(holder.get()), origin, 100, another);
            if (found != null) {
                var pos=found.getFirst();
                if (another && pos.getX() == oldX && pos.getZ() == oldZ) {
                    // Do not report the same structure as the "next" target.
                    sendResult(player,label,false,0,0,0);
                    return;
                }
                int markerY = pos.getY();
                if (isSurfaceStructure(structureId)) {
                    markerY = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            pos.getX(), pos.getZ());
                }
                pos = new net.minecraft.core.BlockPos(pos.getX(), markerY, pos.getZ());
                mh.putString("lastStructureId",structureId); mh.putString("lastStructureLabel",label);
                mh.putString("lastStructureDimension",player.level().dimension().location().toString());
                mh.putBoolean("autoAdvanceStructure",true);
                mh.putInt("lastStructureX",pos.getX()); mh.putInt("lastStructureY",pos.getY()); mh.putInt("lastStructureZ",pos.getZ());
                data.put("MinecraftHelper",mh);
                sendResult(player,label,true,pos.getX(),pos.getY(),pos.getZ());
            } else {
                mh.putBoolean("autoAdvanceStructure", false);
                data.put("MinecraftHelper", mh);
                sendResult(player,label,false,0,0,0);
            }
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
