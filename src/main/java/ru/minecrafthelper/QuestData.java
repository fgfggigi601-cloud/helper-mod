package ru.minecrafthelper;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/** Persistent per-player quest state stored in the player's vanilla Forge persistent data. */
public final class QuestData {
    private static final String ROOT = "MinecraftHelper";
    private QuestData() {}
    private static CompoundTag data(ServerPlayer p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(ROOT)) root.put(ROOT, new CompoundTag());
        return root.getCompound(ROOT);
    }
    public static int get(ServerPlayer p, String key) { return data(p).getInt(key); }
    public static void add(ServerPlayer p, String key, int amount, int target, String title) {
        CompoundTag d = data(p); int before = d.getInt(key);
        if (d.getBoolean(key + "Claimed")) return;
        int after = Math.min(target, before + amount); d.putInt(key, after);
        if (before < target && after >= target) p.sendSystemMessage(Component.literal("§aMinecraft Helper: задание «" + title + "» выполнено! Открой H и забери награду."));
        HelperNetwork.sync(p);
    }
    public static boolean ready(ServerPlayer p, String key, int target) { return get(p,key) >= target && !data(p).getBoolean(key+"Claimed"); }
    public static boolean claim(ServerPlayer p, String key, int target) {
        CompoundTag d=data(p); if (d.getBoolean(key+"Claimed")) { p.sendSystemMessage(Component.literal("§eЭта награда уже получена.")); return false; }
        if (d.getInt(key)<target) { p.sendSystemMessage(Component.literal("§cЗадание ещё не выполнено.")); return false; }
        d.putBoolean(key+"Claimed", true);
        RandomSource r = p.getRandom();
        if (r.nextFloat() < .80f) {
            ItemStack reward = new ItemStack(new net.minecraft.world.item.Item[]{Items.COAL,Items.IRON_INGOT,Items.GOLD_INGOT,Items.COPPER_INGOT,Items.LAPIS_LAZULI,Items.REDSTONE,Items.DIAMOND,Items.EMERALD}[r.nextInt(8)], 4);
            p.getInventory().placeItemBackInInventory(reward);
            p.sendSystemMessage(Component.literal("§aНаграда: 4 случайные руды/ресурса!"));
        } else {
            if (r.nextBoolean()) {
                p.getInventory().placeItemBackInInventory(new ItemStack(Items.DIAMOND_PICKAXE));
                p.sendSystemMessage(Component.literal("§dРедкая награда: алмазная кирка!"));
            } else {
                p.getInventory().placeItemBackInInventory(new ItemStack(Items.ELYTRA));
                p.getInventory().placeItemBackInInventory(new ItemStack(Items.FIREWORK_ROCKET,5));
                p.sendSystemMessage(Component.literal("§dРедкая награда: элитры и 5 фейерверков!"));
            }
        }
        HelperNetwork.sync(p);
        return true;
    }
}
