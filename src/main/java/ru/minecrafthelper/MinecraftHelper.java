package ru.minecrafthelper;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.common.MinecraftForge;

@Mod(MinecraftHelper.MOD_ID)
public class MinecraftHelper {
    public static final String MOD_ID = "minecrafthelper";
    public MinecraftHelper() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        MinecraftForge.EVENT_BUS.register(new CommonEvents());
    }
}
