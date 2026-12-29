package com.alev.seti;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(AlevMod.MOD_ID)
public class AlevMod {
    public static final String MOD_ID = "alev";

    public AlevMod(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();
        ModArmorMaterials.register(modEventBus);
        ModItems.register(modEventBus);
        modEventBus.addListener(this::addCreative);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.ALEV_KILICI);
            event.accept(ModItems.ALEV_KASKI);
            event.accept(ModItems.ALEV_ZIRHI);
            event.accept(ModItems.ALEV_PANTOLONU);
            event.accept(ModItems.ALEV_BOTU);
        }
    }
}
