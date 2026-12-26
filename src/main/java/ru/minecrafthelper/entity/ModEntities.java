package ru.minecrafthelper.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import ru.minecrafthelper.MinecraftHelper;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MinecraftHelper.MOD_ID);
    public static final RegistryObject<EntityType<HelperRobotEntity>> HELPER_ROBOT = ENTITY_TYPES.register("helper_robot",
            () -> EntityType.Builder.of(HelperRobotEntity::new, MobCategory.CREATURE)
                    .sized(0.75F, 1.15F).clientTrackingRange(10).updateInterval(3)
                    .build("minecrafthelper:helper_robot"));

    private ModEntities() {}
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(HELPER_ROBOT.get(), HelperRobotEntity.createAttributes().build());
    }
}
