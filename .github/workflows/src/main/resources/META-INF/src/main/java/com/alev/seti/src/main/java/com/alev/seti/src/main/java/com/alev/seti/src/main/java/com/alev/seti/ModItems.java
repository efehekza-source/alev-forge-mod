package com.alev.seti;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AlevMod.MOD_ID);

    public static final RegistryObject<Item> ALEV_KILICI = ITEMS.register("alev_kilici",
            () -> new AlevKiliciItem(Tiers.NETHERITE,
                    new Item.Properties().fireResistant().attributes(
                            SwordItem.createAttributes(Tiers.NETHERITE, 5, -2.2f))));

    public static final RegistryObject<Item> ALEV_KASKI = ITEMS.register("alev_kaski",
            () -> new ArmorItem(ModArmorMaterials.ALEV_LORDU.getHolder().orElseThrow(),
                    ArmorItem.Type.HELMET,
                    new Item.Properties().fireResistant().durability(ArmorItem.Type.HELMET.getDurability(40))));

    public static final RegistryObject<Item> ALEV_ZIRHI = ITEMS.register("alev_zirhi",
            () -> new ArmorItem(ModArmorMaterials.ALEV_LORDU.getHolder().orElseThrow(),
                    ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().fireResistant().durability(ArmorItem.Type.CHESTPLATE.getDurability(40))));

    public static final RegistryObject<Item> ALEV_PANTOLONU = ITEMS.register("alev_pantolonu",
            () -> new ArmorItem(ModArmorMaterials.ALEV_LORDU.getHolder().orElseThrow(),
                    ArmorItem.Type.LEGGINGS,
                    new Item.Properties().fireResistant().durability(ArmorItem.Type.LEGGINGS.getDurability(40))));

    public static final RegistryObject<Item> ALEV_BOTU = ITEMS.register("alev_botu",
            () -> new ArmorItem(ModArmorMaterials.ALEV_LORDU.getHolder().orElseThrow(),
                    ArmorItem.Type.BOOTS,
                    new Item.Properties().fireResistant().durability(ArmorItem.Type.BOOTS.getDurability(40))));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
