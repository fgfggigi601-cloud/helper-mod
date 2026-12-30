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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;

public final class HelperNetwork {
    private static final String VERSION = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MinecraftHelper.MOD_ID,"main"), () -> VERSION, VERSION::equals, VERSION::equals);
    private HelperNetwork() {}
    public static void register() {
        CHANNEL.messageBuilder(LocateStructure.class,0,NetworkDirection.PLAY_TO_SERVER).encoder(LocateStructure::encode).decoder(LocateStructure::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
        CHANNEL.messageBuilder(StructureResult.class,1,NetworkDirection.PLAY_TO_CLIENT).encoder(StructureResult::encode).decoder(StructureResult::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
        CHANNEL.messageBuilder(ReturnToDeath.class,2,NetworkDirection.PLAY_TO_SERVER).encoder(ReturnToDeath::encode).decoder(ReturnToDeath::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
        CHANNEL.messageBuilder(TogglePanel.class,3,NetworkDirection.PLAY_TO_SERVER).encoder(TogglePanel::encode).decoder(TogglePanel::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
        CHANNEL.messageBuilder(PanelState.class,4,NetworkDirection.PLAY_TO_CLIENT).encoder(PanelState::encode).decoder(PanelState::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
    }
    public static void locateStructure(String id, String label) { CHANNEL.sendToServer(new LocateStructure(id,label)); }
    public static void returnToDeath() { CHANNEL.sendToServer(new ReturnToDeath()); }
    public static void setPanelOpen(boolean open) { CHANNEL.sendToServer(new TogglePanel(open)); }

    public static class TogglePanel {
        private final boolean open;
        public TogglePanel(boolean open) { this.open = open; }
        public TogglePanel(FriendlyByteBuf b) { this.open = b.readBoolean(); }
        public void encode(FriendlyByteBuf b) { b.writeBoolean(open); }
        public void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) return;
                player.getPersistentData().putBoolean("MinecraftHelperPanelOpen", open);
                CHANNEL.send(PacketDistributor.ALL.noArg(), new PanelState(player.getUUID(), open));
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class PanelState {
        private final java.util.UUID playerId;
        private final boolean open;
        public PanelState(java.util.UUID playerId, boolean open) { this.playerId = playerId; this.open = open; }
        public PanelState(FriendlyByteBuf b) { this.playerId = b.readUUID(); this.open = b.readBoolean(); }
        public void encode(FriendlyByteBuf b) { b.writeUUID(playerId); b.writeBoolean(open); }
        public void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> ru.minecrafthelper.client.ClientPacketHandler.panelState(playerId, open));
            ctx.get().setPacketHandled(true);
        }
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
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new StructureResult(label, player.level().dimension().location().toString(), false, 0, 0, 0));
                return;
            }
            var data = player.getPersistentData();
            long now = player.level().getGameTime();
            if (now - data.getLong("MinecraftHelperLastLocateTick") < 5) return;
            data.putLong("MinecraftHelperLastLocateTick", now);
            var level = player.serverLevel();
            var key = new ResourceLocation(structureId);
            var structureKey = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, key);
            var registry = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = registry.getHolder(structureKey);
            if (holder.isEmpty()) { sendResult(player,label,false,0,0,0); return; }
            var origin = player.blockPosition();
            BlockPos pos;
            if (structureId.equals("minecraft:village_plains")) {
                // Sample nearby search origins, collect distinct candidates, then rank
                // by actual distance from the player. Keep only the two closest.
                List<BlockPos> candidates = new ArrayList<>();
                int[][] offsets = {{0,0},{512,0},{-512,0},{0,512},{0,-512},{512,512},{512,-512},{-512,512},{-512,-512}};
                for (int[] offset : offsets) {
                    BlockPos sample = origin.offset(offset[0],0,offset[1]);
                    var candidate = level.getChunkSource().getGenerator().findNearestMapStructure(level,
                            net.minecraft.core.HolderSet.direct(holder.get()), sample, 100, false);
                    if (candidate != null) {
                        BlockPos cp = candidate.getFirst();
                        boolean duplicate = candidates.stream().anyMatch(existing -> existing.distSqr(cp) < 64.0);
                        if (!duplicate) candidates.add(cp);
                    }
                }
                // A village within 30 horizontal blocks is temporarily ineligible.
                // Filter it BEFORE ranking, so it can never become the selected target.
                candidates.removeIf(cp -> {
                    double dx = cp.getX() + 0.5 - player.getX();
                    double dz = cp.getZ() + 0.5 - player.getZ();
                    return dx * dx + dz * dz <= 900.0;
                });
                candidates.sort(Comparator.comparingDouble(cp -> {
                    double dx = cp.getX() + 0.5 - player.getX();
                    double dz = cp.getZ() + 0.5 - player.getZ();
                    return dx * dx + dz * dz;
                }));
                if (candidates.isEmpty()) { sendResult(player,label,false,0,0,0); return; }
                int count = Math.min(2,candidates.size());
                // Toggle only across the two currently nearest eligible villages.
                int previous = data.getInt("MinecraftHelperVillageChoice");
                int next = count == 1 ? 0 : (previous + 1) % count;
                data.putInt("MinecraftHelperVillageChoice", next);
                pos = candidates.get(next);
                data.putInt("MinecraftHelperVillageA_X", candidates.get(0).getX());
                data.putInt("MinecraftHelperVillageA_Z", candidates.get(0).getZ());
                if (count > 1) {
                    data.putInt("MinecraftHelperVillageB_X", candidates.get(1).getX());
                    data.putInt("MinecraftHelperVillageB_Z", candidates.get(1).getZ());
                }
            } else {
                var found = level.getChunkSource().getGenerator().findNearestMapStructure(level,
                        net.minecraft.core.HolderSet.direct(holder.get()), origin, 100, false);
                if (found == null) { sendResult(player,label,false,0,0,0); return; }
                pos = found.getFirst();
            }
            {
                int targetY=pos.getY();
                // Surface structures use the generated surface height, not the structure start's underground anchor.
                boolean underground=structureId.equals("minecraft:stronghold") || structureId.equals("minecraft:ancient_city");
                if(!underground){
                    int surface=level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,pos.getX(),pos.getZ());
                    if(surface>level.getMinBuildHeight()) targetY=surface;
                }
                sendResult(player,label,true,pos.getX(),targetY,pos.getZ());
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
