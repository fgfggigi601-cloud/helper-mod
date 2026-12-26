package ru.minecrafthelper;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraft.network.FriendlyByteBuf;
import java.util.function.Supplier;

public final class HelperNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MinecraftHelper.MOD_ID,"main"), () -> VERSION, VERSION::equals, VERSION::equals);
    private HelperNetwork() {}
    public static void register() {
        CHANNEL.messageBuilder(ClaimQuest.class,0,NetworkDirection.PLAY_TO_SERVER).encoder(ClaimQuest::encode).decoder(ClaimQuest::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
        CHANNEL.messageBuilder(QuestSync.class,1,NetworkDirection.PLAY_TO_CLIENT).encoder(QuestSync::encode).decoder(QuestSync::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
        CHANNEL.messageBuilder(LocateStructure.class,2,NetworkDirection.PLAY_TO_SERVER).encoder(LocateStructure::encode).decoder(LocateStructure::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
        CHANNEL.messageBuilder(StructureResult.class,3,NetworkDirection.PLAY_TO_CLIENT).encoder(StructureResult::encode).decoder(StructureResult::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
        CHANNEL.messageBuilder(ReturnToDeath.class,4,NetworkDirection.PLAY_TO_SERVER).encoder(ReturnToDeath::encode).decoder(ReturnToDeath::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
        CHANNEL.messageBuilder(SummonRobot.class,5,NetworkDirection.PLAY_TO_SERVER).encoder(SummonRobot::encode).decoder(SummonRobot::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
        CHANNEL.messageBuilder(RobotCommand.class,6,NetworkDirection.PLAY_TO_SERVER).encoder(RobotCommand::encode).decoder(RobotCommand::new).consumerMainThread((msg,ctx) -> msg.handle(ctx)).add();
    }
    public static void claim(String id) { CHANNEL.sendToServer(new ClaimQuest(id)); }
    public static void locateStructure(String id, String label) { CHANNEL.sendToServer(new LocateStructure(id,label)); }
    public static void returnToDeath() { CHANNEL.sendToServer(new ReturnToDeath()); }
    public static void summonRobot() { CHANNEL.sendToServer(new SummonRobot()); }
    public static void robotCommand(String command) { CHANNEL.sendToServer(new RobotCommand(command)); }
    public static void sync(ServerPlayer player) {
        var d = player.getPersistentData().getCompound("MinecraftHelper");
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new QuestSync(
                d.getInt("zombie"), d.getInt("jump"), d.getInt("craft"),
                d.getBoolean("zombieClaimed"), d.getBoolean("jumpClaimed"), d.getBoolean("craftClaimed")));
    }
    public static class ClaimQuest {
        private final String id;
        public ClaimQuest(String id){this.id=id;}
        public ClaimQuest(FriendlyByteBuf b){this.id=b.readUtf(32);}
        public void encode(FriendlyByteBuf b){b.writeUtf(id,32);}
        public void handle(Supplier<NetworkEvent.Context> ctx){
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) return;
                switch(id){case "zombie" -> QuestData.claim(player,"zombie",1);case "jump" -> QuestData.claim(player,"jump",10);case "craft" -> QuestData.claim(player,"craft",1);}
                HelperNetwork.sync(player);
            }); ctx.get().setPacketHandled(true);
        }
    }
    public static class RobotCommand {
        private final String command;
        public RobotCommand(String value){command=value;}
        public RobotCommand(FriendlyByteBuf b){command=b.readUtf(32);}
        public void encode(FriendlyByteBuf b){b.writeUtf(command,32);}
        public void handle(Supplier<NetworkEvent.Context> ctx){ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            var robot = player.serverLevel().getEntitiesOfClass(ru.minecrafthelper.entity.HelperRobotEntity.class,
                    player.getBoundingBox().inflate(256), r -> r.getOwner() == player).stream().findFirst().orElse(null);
            if (robot == null) { player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§eРобот рядом не найден. Сначала вызови его.")); return; }
            switch (command) {
                case "combat" -> { robot.toggleCombat(); player.sendSystemMessage(net.minecraft.network.chat.Component.literal(robot.isCombatEnabled() ? "§aЗащита робота включена." : "§eРобот прекратил атаки.")); }
                case "collect" -> { robot.toggleCollecting(); player.sendSystemMessage(net.minecraft.network.chat.Component.literal(robot.isCollecting() ? "§aРобот собирает выпавшие предметы рядом." : "§eСбор предметов остановлен.")); }
                case "transfer" -> { robot.transferCargoTo(player); player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aПредметы из инвентаря робота переданы. В роботе осталось: "+robot.cargoCount())); }
            }
        });ctx.get().setPacketHandled(true);}
    }
    public static class SummonRobot {
        public SummonRobot() {}
        public SummonRobot(FriendlyByteBuf b) {}
        public void encode(FriendlyByteBuf b) {}
        public void handle(Supplier<NetworkEvent.Context> ctx){ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            var level = player.serverLevel();
            boolean already = !level.getEntitiesOfClass(ru.minecrafthelper.entity.HelperRobotEntity.class,
                    player.getBoundingBox().inflate(256), robot -> robot.getOwner() == player).isEmpty();
            if (already) { player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§eУ тебя уже есть активный робот-помощник.")); return; }
            if (player.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND) < 5) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cДля вызова робота нужно 5 алмазов.")); return;
            }
            int remaining = 5;
            for (int i=0;i<player.getInventory().getContainerSize() && remaining>0;i++) {
                var stack = player.getInventory().getItem(i);
                if (stack.is(net.minecraft.world.item.Items.DIAMOND)) {
                    int take = Math.min(remaining, stack.getCount()); stack.shrink(take); remaining -= take;
                }
            }
            var robot = ru.minecrafthelper.entity.ModEntities.HELPER_ROBOT.get().create(level);
            if (robot == null) {
                player.getInventory().placeItemBackInInventory(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,5));
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cНе удалось создать робота. Алмазы возвращены.")); return;
            }
            robot.moveTo(player.getX()+1.2, player.getY(), player.getZ()+0.5, player.getYRot(), 0);
            robot.tame(player); robot.setOrderedToSit(false); robot.setPersistenceRequired();
            robot.setCustomName(net.minecraft.network.chat.Component.literal("Робот-помощник")); robot.setCustomNameVisible(true);
            if (level.addFreshEntity(robot)) player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aРобот-помощник вызван! Он будет следовать за тобой и защищать от монстров 10 минут. Стоимость: 5 алмазов."));
            else {
                player.getInventory().placeItemBackInInventory(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,5));
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cВызов не удался. Алмазы возвращены."));
            }
        });ctx.get().setPacketHandled(true);}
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
            if (!java.util.Set.of("minecraft:village_plains","minecraft:stronghold","minecraft:bastion_remnant","minecraft:ancient_city","minecraft:mansion","minecraft:desert_pyramid","minecraft:jungle_pyramid","minecraft:ocean_monument","minecraft:ruined_portal","minecraft:fortress").contains(structureId)) return;
            var playerData = player.getPersistentData();
            long now = player.level().getGameTime();
            long lastLocate = playerData.getLong("MinecraftHelperLastLocateTick");
            if (lastLocate != 0 && now - lastLocate < 40) { player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§eПодожди немного перед следующим поиском структуры.")); return; }
            playerData.putLong("MinecraftHelperLastLocateTick", now);
            net.minecraft.server.level.ServerLevel level = player.serverLevel();
            net.minecraft.resources.ResourceLocation key = new net.minecraft.resources.ResourceLocation(structureId);
            var structureKey = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, key);
            var structureRegistry = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
            var holder = structureRegistry.getHolder(structureKey);
            if(holder.isEmpty()) { CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new StructureResult(label, player.level().dimension().location().toString(), false, 0,0,0)); return; }
            var set = net.minecraft.core.HolderSet.direct(holder.get());
            var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, set, player.blockPosition(), 100, false);
            if(found != null) {
                var pos = found.getFirst();
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new StructureResult(label, player.level().dimension().location().toString(), true, pos.getX(),pos.getY(),pos.getZ()));
            } else CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new StructureResult(label, player.level().dimension().location().toString(), false, 0,0,0));
        });ctx.get().setPacketHandled(true);}
    }
    public static class StructureResult {
        private final String label, dimension; private final boolean found; private final int x,y,z;
        public StructureResult(String l,String d,boolean f,int px,int py,int pz){label=l;dimension=d;found=f;x=px;y=py;z=pz;}
        public StructureResult(FriendlyByteBuf b){label=b.readUtf(64);dimension=b.readUtf(128);found=b.readBoolean();x=b.readInt();y=b.readInt();z=b.readInt();}
        public void encode(FriendlyByteBuf b){b.writeUtf(label,64);b.writeUtf(dimension,128);b.writeBoolean(found);b.writeInt(x);b.writeInt(y);b.writeInt(z);}
        public void handle(Supplier<NetworkEvent.Context> ctx){ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ru.minecrafthelper.client.ClientPacketHandler.structureResult(label,dimension,found,x,y,z))
        );ctx.get().setPacketHandled(true);}
    }
    public static class QuestSync {
        private final int zombie, jump, craft;
        private final boolean zombieClaimed, jumpClaimed, craftClaimed;
        public QuestSync(int z,int j,int c,boolean zc,boolean jc,boolean cc){zombie=z;jump=j;craft=c;zombieClaimed=zc;jumpClaimed=jc;craftClaimed=cc;}
        public QuestSync(FriendlyByteBuf b){zombie=b.readVarInt();jump=b.readVarInt();craft=b.readVarInt();zombieClaimed=b.readBoolean();jumpClaimed=b.readBoolean();craftClaimed=b.readBoolean();}
        public void encode(FriendlyByteBuf b){b.writeVarInt(zombie);b.writeVarInt(jump);b.writeVarInt(craft);b.writeBoolean(zombieClaimed);b.writeBoolean(jumpClaimed);b.writeBoolean(craftClaimed);}
        public void handle(Supplier<NetworkEvent.Context> ctx){ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ru.minecrafthelper.client.ClientPacketHandler.questSync(zombie,jump,craft,zombieClaimed,jumpClaimed,craftClaimed))
        );ctx.get().setPacketHandled(true);}
    }
}
