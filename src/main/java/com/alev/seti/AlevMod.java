package com.alev.seti;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.List;

@Mod(AlevMod.MOD_ID)
public class AlevMod {
    public static final String MOD_ID = "alev";

    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, MOD_ID);

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    public static final RegistryObject<ArmorMaterial> ALEV_LORDU = ARMOR_MATERIALS.register("alev_lordu", () -> {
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
                List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(MOD_ID, "alev_lordu"))),
                3.5f,
                0.15f
        );
    });

    public static final RegistryObject<Item> ALEV_KILICI = ITEMS.register("alev_kilici",
            () -> new SwordItem(Tiers.NETHERITE,
                    new Item.Properties().fireResistant().attributes(
                            SwordItem.createAttributes(Tiers.NETHERITE, 5, -2.2f))) {
                @Override
                public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
                    target.igniteForSeconds(6);
                    return super.hurtEnemy(stack, target, attacker);
                }

                @Override
                public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                    ItemStack stack = player.getItemInHand(hand);
                    if (!level.isClientSide) {
                        if (player.isShiftKeyDown()) {
                            Vec3 targetPos = player.position().add(player.getLookAngle().scale(8.0));
                            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                            if (bolt != null) {
                                bolt.moveTo(BlockPos.containing(targetPos), 0.0f, 0.0f);
                                level.addFreshEntity(bolt);
                            }
                            player.getCooldowns().addCooldown(this, 120);
                        } else {
                            Vec3 look = player.getLookAngle();
                            for (int i = -1; i <= 1; i++) {
                                double px = player.getX() + look.x * 2 + (i * 0.8);
                                double py = player.getEyeY() + 1.5;
                                double pz = player.getZ() + look.z * 2 + (i * 0.8);
                                SmallFireball fb = new SmallFireball(level, player, new Vec3(look.x, -0.3, look.z));
                                fb.setPos(px, py, pz);
                                level.addFreshEntity(fb);
                            }
                            player.getCooldowns().addCooldown(this, 1200);
                        }
                    }
                    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
                }
            });

    public static final RegistryObject<Item> ALEV_KASKI = ITEMS.register("alev_kaski",
            () -> new ArmorItem(ALEV_LORDU.getHolder().orElseThrow(),
                    ArmorItem.Type.HELMET,
                    new Item.Properties().fireResistant().durability(ArmorItem.Type.HELMET.getDurability(40))));

    public static final RegistryObject<Item> ALEV_ZIRHI = ITEMS.register("alev_zirhi",
            () -> new ArmorItem(ALEV_LORDU.getHolder().orElseThrow(),
                    ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().fireResistant().durability(ArmorItem.Type.CHESTPLATE.getDurability(40))));

    public static final RegistryObject<Item> ALEV_PANTOLONU = ITEMS.register("alev_pantolonu",
            () -> new ArmorItem(ALEV_LORDU.getHolder().orElseThrow(),
                    ArmorItem.Type.LEGGINGS,
                    new Item.Properties().fireResistant().durability(ArmorItem.Type.LEGGINGS.getDurability(40))));

    public static final RegistryObject<Item> ALEV_BOTU = ITEMS.register("alev_botu",
            () -> new ArmorItem(ALEV_LORDU.getHolder().orElseThrow(),
                    ArmorItem.Type.BOOTS,
                    new Item.Properties().fireResistant().durability(ArmorItem.Type.BOOTS.getDurability(40))));

    public AlevMod(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();
        ARMOR_MATERIALS.register(modEventBus);
        ITEMS.register(modEventBus);
        modEventBus.addListener(this::addCreative);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ALEV_KILICI);
            event.accept(ALEV_KASKI);
            event.accept(ALEV_ZIRHI);
            event.accept(ALEV_PANTOLONU);
            event.accept(ALEV_BOTU);
        }
    }
}
