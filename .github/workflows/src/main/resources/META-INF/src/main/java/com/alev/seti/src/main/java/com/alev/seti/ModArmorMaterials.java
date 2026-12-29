package com.alev.seti;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.List;

public class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, AlevMod.MOD_ID);

    public static final RegistryObject<ArmorMaterial> ALEV_LORDU = ARMOR_MATERIALS.register("alev_lordu",
            () -> {
                EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
                defense.put(ArmorItem.Type.BOOTS, 4);
                defense.put(ArmorItem.Type.LEGGINGS, 7);
                defense.put(ArmorItem.Type.CHESTPLATE, 9);
                defense.put(ArmorItem.Type.HELMET, 4);
                defense.put(ArmorItem.Type.BODY, 11);

                return new ArmorMaterial(
                        defense,
                        18,
                        SoundEvents.ARMOR_EQUIP_NETHERITE,
                        () -> Ingredient.of(Items.NETHERITE_INGOT),
                        List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(AlevMod.MOD_ID, "alev_lordu"))),
                        3.5f,
                        0.15f
                );
            });

    public static void register(IEventBus eventBus) {
        ARMOR_MATERIALS.register(eventBus);
    }
}
