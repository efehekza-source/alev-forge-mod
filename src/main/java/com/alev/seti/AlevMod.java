package com.alev.seti;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.lwjgl.glfw.GLFW;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod(AlevMod.MOD_ID)
public class AlevMod {
    public static final String MOD_ID = "alev";

    private static final Map<UUID, Long> FIREBALL_COOLDOWN_END = new HashMap<>();
    private static final Map<UUID, Long> LIGHTNING_COOLDOWN_END = new HashMap<>();

    private static final long FIREBALL_COOLDOWN_TICKS = 300L;   // 15 saniye
    private static final long LIGHTNING_COOLDOWN_TICKS = 600L;  // 30 saniye

    public static final SimpleChannel NETWORK = ChannelBuilder
            .named(ResourceLocation.fromNamespaceAndPath(MOD_ID, "main"))
            .networkProtocolVersion(1)
            .simpleChannel();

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
                            SwordItem.createAttributes(Tiers.NETHERITE, 6, -2.2f))) {
                @Override
                public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
                    target.igniteForSeconds(8);
                    if (attacker.level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 22, 0.35, 0.5, 0.35, 0.08);
                        serverLevel.sendParticles(ParticleTypes.LAVA, target.getX(), target.getY() + 1.0, target.getZ(), 8, 0.3, 0.4, 0.3, 0.1);
                    }
                    return super.hurtEnemy(stack, target, attacker);
                }

                @Override
                public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                    ItemStack stack = player.getItemInHand(hand);
                    if (!level.isClientSide) {
                        long now = level.getGameTime();
                        long end = FIREBALL_COOLDOWN_END.getOrDefault(player.getUUID(), 0L);

                        if (now >= end) {
                            Vec3 look = player.getLookAngle().normalize();
                            Vec3 right = new Vec3(-look.z, 0.0, look.x).normalize();

                            // Toplar artık dar hizada, doğrudan nişangaha gidiyor!
                            for (int i = -2; i <= 2; i++) {
                                // Dar açı (0.05) sayesinde hedefe toplu ve isabetli gider
                                Vec3 dir = look.add(right.scale(i * 0.05)).normalize();
                                double px = player.getX() + look.x * 1.5 + right.x * (i * 0.25);
                                double py = player.getEyeY() - 0.15;
                                double pz = player.getZ() + look.z * 1.5 + right.z * (i * 0.25);

                                SmallFireball fb = new SmallFireball(level, player, dir) {
                                    @Override
                                    protected void onHitEntity(EntityHitResult result) {
                                        if (result.getEntity() instanceof SmallFireball || result.getEntity() == player) {
                                            return;
                                        }
                                        if (result.getEntity() instanceof LivingEntity target) {
                                            target.hurt(this.damageSources().fireball(this, player), 14.0f);
                                            target.igniteForSeconds(10);
                                        }
                                        this.discard();
                                    }
                                };
                                fb.setPos(px, py, pz);
                                level.addFreshEntity(fb);
                            }
                            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                                    SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 0.85F);
                            FIREBALL_COOLDOWN_END.put(player.getUUID(), now + FIREBALL_COOLDOWN_TICKS);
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

        NETWORK.messageBuilder(LightningPacket.class, 0)
                .encoder((msg, buf) -> {})
                .decoder(buf -> new LightningPacket())
                .consumerMainThread((msg, ctx) -> {
                    ServerPlayer player = ctx.getSender();
                    if (player != null && player.getMainHandItem().is(ALEV_KILICI.get())) {
                        long now = player.level().getGameTime();
                        long end = LIGHTNING_COOLDOWN_END.getOrDefault(player.getUUID(), 0L);

                        if (now >= end) {
                            HitResult hit = player.pick(60.0D, 0.0F, false);
                            Vec3 targetPos = hit.getLocation();
                            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(player.level());
                            if (bolt != null) {
                                bolt.moveTo(BlockPos.containing(targetPos), 0.0f, 0.0f);
                                player.level().addFreshEntity(bolt);
                            }
                            LIGHTNING_COOLDOWN_END.put(player.getUUID(), now + LIGHTNING_COOLDOWN_TICKS);
                        }
                    }
                })
                .add();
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

    public static class LightningPacket {}

    @Mod.EventBusSubscriber(modid = MOD_ID)
    public static class CommonForgeEvents {
        @SubscribeEvent
        public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
            Player player = event.player;
            long now = player.level().getGameTime();

            // Kılıç eldeyken sürekli küçük alev partikülleri çıksın
            if (player.getMainHandItem().is(ALEV_KILICI.get()) && now % 2 == 0 && player.level() instanceof ServerLevel sl) {
                Vec3 look = player.getLookAngle();
                sl.sendParticles(ParticleTypes.FLAME,
                        player.getX() + look.x * 0.8,
                        player.getY() + 1.1 + look.y * 0.5,
                        player.getZ() + look.z * 0.8,
                        2, 0.15, 0.15, 0.15, 0.02);
            }

            boolean fullSet =
                    player.getItemBySlot(EquipmentSlot.HEAD).is(ALEV_KASKI.get()) &&
                    player.getItemBySlot(EquipmentSlot.CHEST).is(ALEV_ZIRHI.get()) &&
                    player.getItemBySlot(EquipmentSlot.LEGS).is(ALEV_PANTOLONU.get()) &&
                    player.getItemBySlot(EquipmentSlot.FEET).is(ALEV_BOTU.get());

            if (fullSet) {
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0, false, false, true));
                if (now % 3 == 0 && player.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.3, player.getZ(), 3, 0.25, 0.3, 0.25, 0.02);
                    if (now % 6 == 0) {
                        sl.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY() + 1.2, player.getZ(), 1, 0.2, 0.1, 0.2, 0.01);
                    }
                }
            }

            if (player.getMainHandItem().is(ALEV_KILICI.get()) && now % 5 == 0) {
                long fbRem = Math.max(0L, FIREBALL_COOLDOWN_END.getOrDefault(player.getUUID(), 0L) - now);
                long ltRem = Math.max(0L, LIGHTNING_COOLDOWN_END.getOrDefault(player.getUUID(), 0L) - now);

                String fbText = fbRem > 0 ? String.format("§c%dsn", (fbRem + 19) / 20) : "§aHAZIR";
                String ltText = ltRem > 0 ? String.format("§c%dsn", (ltRem + 19) / 20) : "§aHAZIR";

                player.displayClientMessage(
                        Component.literal("§6Alev Topu: " + fbText + "  §7|  §eYıldırım: " + ltText)
                                .withStyle(ChatFormatting.BOLD),
                        true
                );
            }
        }
    }

    @Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        public static final KeyMapping LIGHTNING_KEY = new KeyMapping(
                "key.alev.lightning",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_F,
                "key.categories.alev"
        );

        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(LIGHTNING_KEY);
        }
    }

    @Mod.EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                while (ClientModEvents.LIGHTNING_KEY.consumeClick()) {
                    NETWORK.send(new LightningPacket(), PacketDistributor.SERVER.noArg());
                }
            }
        }
    }
}
