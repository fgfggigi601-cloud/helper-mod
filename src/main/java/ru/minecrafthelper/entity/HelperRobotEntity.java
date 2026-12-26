package ru.minecrafthelper.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;

/** A custom tameable mechanical companion. It protects its owner and follows using vanilla pathfinding. */
public class HelperRobotEntity extends TamableAnimal {
    private static final int WORK_TICKS = 10 * 60 * 20;
    private int remainingWorkTicks = WORK_TICKS;
    private boolean collecting = false;
    private boolean combatEnabled = true;
    private int collectCooldown = 0;
    private final SimpleContainer cargo = new SimpleContainer(9);

    public HelperRobotEntity(EntityType<? extends TamableAnimal> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 26.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.65D);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, true));
        goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.1D, 5.0F, 2.0F, true));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, true) {
            @Override public boolean canUse() { return combatEnabled && super.canUse(); }
            @Override public boolean canContinueToUse() { return combatEnabled && super.canContinueToUse(); }
        });
    }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide && isTame()) {
            if (collecting && getTarget() == null && !isOrderedToSit()) collectNearbyItems();
            if (--remainingWorkTicks <= 0) {
                if (getOwner() instanceof Player owner) owner.sendSystemMessage(net.minecraft.network.chat.Component.literal("§eТаймер работы робота закончился. Он отключился."));
                discard();
            }
        }
    }

    public int getRemainingWorkTicks() { return remainingWorkTicks; }
    public boolean isCollecting() { return collecting; }
    public boolean isCombatEnabled() { return combatEnabled; }
    public void toggleCollecting() { collecting = !collecting; }
    public void toggleCombat() { combatEnabled = !combatEnabled; if (!combatEnabled) setTarget(null); }
    public int cargoCount() { int count=0; for (int i=0;i<cargo.getContainerSize();i++) { ItemStack stack=cargo.getItem(i); if (!stack.isEmpty()) count += stack.getCount(); } return count; }
    private void collectNearbyItems() {
        if (--collectCooldown > 0) return;
        collectCooldown = 10;
        ItemEntity item = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(9.0D), e -> e.isAlive() && !e.getItem().isEmpty())
                .stream().min(java.util.Comparator.comparingDouble(e -> this.distanceToSqr(e))).orElse(null);
        if (item == null) return;
        getNavigation().moveTo(item, 1.15D);
        if (distanceToSqr(item) <= 2.25D) {
            ItemStack remainder = cargo.addItem(item.getItem().copy());
            if (remainder.isEmpty()) item.discard(); else item.setItem(remainder);
        }
    }
    public void transferCargoTo(Player player) {
        for (int i=0;i<cargo.getContainerSize();i++) {
            ItemStack stack = cargo.getItem(i);
            if (stack.isEmpty()) continue;
            ItemStack copy = stack.copy();
            player.getInventory().add(copy);
            cargo.setItem(i, copy);
        }
        cargo.setChanged();
    }
    public void returnToOwnerSpawn(net.minecraft.server.level.ServerPlayer owner) {
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension = owner.getRespawnDimension();
        net.minecraft.server.level.ServerLevel destination = owner.getServer().getLevel(dimension);
        if (destination == null) destination = owner.serverLevel();
        net.minecraft.core.BlockPos spawn = owner.getRespawnPosition();
        if (spawn == null) spawn = destination.getSharedSpawnPos();
        HelperRobotEntity robot = this;
        if (level() != destination) {
            net.minecraft.world.entity.Entity changed = changeDimension(destination);
            if (changed instanceof HelperRobotEntity moved) robot = moved;
        }
        robot.moveTo(spawn.getX()+1.5, spawn.getY(), spawn.getZ()+0.5, robot.getYRot(), 0);
        robot.setOrderedToSit(true);
    }
    public void waitForOwnerAgain() { setOrderedToSit(false); }
    @Override public boolean canBeLeashed(net.minecraft.world.entity.player.Player player) { return false; }
    @Override public boolean isFood(net.minecraft.world.item.ItemStack stack) { return false; }
    @Override public net.minecraft.world.entity.AgeableMob getBreedOffspring(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.AgeableMob partner) { return null; }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("RemainingWorkTicks", remainingWorkTicks);
        tag.putBoolean("Collecting", collecting); tag.putBoolean("CombatEnabled", combatEnabled);
        tag.put("Cargo", cargo.createTag());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("RemainingWorkTicks")) remainingWorkTicks = Math.max(0, tag.getInt("RemainingWorkTicks"));
        collecting = tag.getBoolean("Collecting"); combatEnabled = !tag.contains("CombatEnabled") || tag.getBoolean("CombatEnabled");
        if (tag.contains("Cargo", 9)) cargo.fromTag(tag.getList("Cargo", 10));
    }
}
