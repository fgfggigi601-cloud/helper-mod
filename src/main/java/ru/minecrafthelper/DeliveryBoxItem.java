package ru.minecrafthelper;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

public class DeliveryBoxItem extends Item {
    public DeliveryBoxItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide && context.getPlayer() != null) {
            Player player = context.getPlayer();
            ItemStack reward = new ItemStack(Items.DIAMOND, 4);
            player.getInventory().placeItemBackInInventory(reward);
            context.getItemInHand().shrink(1);
            level.levelEvent(2001, context.getClickedPos(), 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
