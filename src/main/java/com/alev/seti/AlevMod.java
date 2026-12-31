package com.alev.seti;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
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

import java.util.*;

@Mod(AlevMod.MOD_ID)
public class AlevMod {
    public static final String MOD_ID = "alev";

    // Bekleme süreleri ve Titan (Mech) süresi
    private static final Map<UUID, Long> FIREBALL_COOLDOWN_END = new HashMap<>();
    private static final Map<UUID, Long> LIGHTNING_COOLDOWN_END = new HashMap<>();
    private static final Map<UUID, Long> MECH_END = new HashMap<>();

    private static final long FIREBALL_COOLDOWN_TICKS = 300L;   // 15 sn
    private static final long LIGHTNING_COOLDOWN_TICKS = 600L;  // 30 sn
    private static final long MECH_DURATION_TICKS = 6000L;      // 5 dakika (300 sn)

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

    // === SİLAH VE ZIRHLAR ===
    public static final RegistryObject<Item> ALEV_KILICI = ITEMS.register("alev_kilici",
            () -> new SwordItem(Tiers.NETHERITE,
                    new Item.Properties().fireResistant().attributes(
                            SwordItem.createAttributes(Tiers.NETHERITE, 6, -2.2f))) {
                @Override
                public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
                    target.igniteForSeconds(8);
                    if (attacker.level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 18, 0.35, 0.5, 0.35, 0.06);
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

                            for (int i = -2; i <= 2; i++) {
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

    // === 3 ÇEŞİT ÇANTA (Offhand / Sol El slotuna takıldığında kapasiteyi artırır) ===
    public static final RegistryObject<Item> KUCUK_CANTA = ITEMS.register("kucuk_canta",
            () -> new Item(new Item.Properties().stacksTo(1).fireResistant()));

    public static final RegistryObject<Item> ORTA_CANTA = ITEMS.register("orta_canta",
            () -> new Item(new Item.Properties().stacksTo(1).fireResistant()));

    public static final RegistryObject<Item> BUYUK_CANTA = ITEMS.register("buyuk_canta",
            () -> new Item(new Item.Properties().stacksTo(1).fireResistant()));

    // === AĞIRLIK HESAPLAMA SİSTEMİ ===
    public static double getItemWeight(ItemStack stack) {
        if (stack.isEmpty()) return 0.0;
        Item item = stack.getItem();

        // Kendi mod eşyalarımız
        if (item == ALEV_KILICI.get() || item == ALEV_KASKI.get() || item == ALEV_ZIRHI.get()
                || item == ALEV_PANTOLONU.get() || item == ALEV_BOTU.get()) {
            return 4.0;
        }
        if (item == KUCUK_CANTA.get() || item == ORTA_CANTA.get() || item == BUYUK_CANTA.get()) {
            return 1.0;
        }

        // Zırhlar
        if (item instanceof ArmorItem armor) {
            return switch (armor.getType()) {
                case CHESTPLATE -> 4.0;
                case LEGGINGS -> 3.0;
                case HELMET -> 2.0;
                case BOOTS -> 2.0;
                default -> 2.5;
            };
        }

        // Kılıç, kazma, balta, kürek, çapa vb.
        if (item instanceof TieredItem || item instanceof ShieldItem || item instanceof TridentItem || item instanceof CrossbowItem || item instanceof BowItem) {
            return 2.5;
        }

        // Yiyecekler ve iksirler
        if (stack.has(DataComponents.FOOD) || item instanceof PotionItem) {
            return 0.2;
        }

        // Bloklar (Ağır bloklar daha ağır!)
        if (item instanceof BlockItem blockItem) {
            var block = blockItem.getBlock();
            if (block == Blocks.NETHERITE_BLOCK || block == Blocks.IRON_BLOCK || block == Blocks.GOLD_BLOCK || block == Blocks.DIAMOND_BLOCK || block == Blocks.OBSIDIAN || block == Blocks.ANVIL) {
                return 2.5;
            }
            if (block == Blocks.STONE || block == Blocks.COBBLESTONE || block == Blocks.DEEPSLATE || block == Blocks.BRICKS) {
                return 1.0;
            }
            return 0.5;
        }

        // Diğer tüm vanilla / modlu eşyalar
        return 0.25;
    }

    public static double getTotalWeight(Player player) {
        double total = 0.0;
        for (ItemStack s : player.getInventory().items) {
            total += getItemWeight(s) * s.getCount();
        }
        for (ItemStack s : player.getInventory().armor) {
            total += getItemWeight(s) * s.getCount();
        }
        for (ItemStack s : player.getInventory().offhand) {
            total += getItemWeight(s) * s.getCount();
        }
        return total;
    }

    public static double getMaxWeight(Player player) {
        ItemStack offhand = player.getOffhandItem();
        if (offhand.is(BUYUK_CANTA.get())) return 100.0;
        if (offhand.is(ORTA_CANTA.get())) return 80.0;
        if (offhand.is(KUCUK_CANTA.get())) return 65.0;
        return 50.0; // Çantasız varsayılan
    }

    public AlevMod(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();
        ARMOR_MATERIALS.register(modEventBus);
        ITEMS.register(modEventBus);
        modEventBus.addListener(this::addCreative);

        // F Tuşu -> Yıldırım paketi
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

        // C Tuşu -> Alev Titanı (Mech) dönüşüm paketi
        NETWORK.messageBuilder(MechTogglePacket.class, 1)
                .encoder((msg, buf) -> {})
                .decoder(buf -> new MechTogglePacket())
                .consumerMainThread((msg, ctx) -> {
                    ServerPlayer player = ctx.getSender();
                    if (player == null) return;
                    long now = player.level().getGameTime();
                    UUID id = player.getUUID();
                    boolean active = MECH_END.getOrDefault(id, 0L) > now;

                    if (active) {
                        MECH_END.remove(id);
                        setPlayerScale(player, 1.0);
                        player.sendSystemMessage(Component.literal("§7[Alev Titanı] §cDevre dışı bırakıldı."));
                    } else {
                        MECH_END.put(id, now + MECH_DURATION_TICKS);
                        setPlayerScale(player, 1.7); // Çok devasa değil, heybetli Titan boyutu
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0f, 0.6f);
                        player.sendSystemMessage(Component.literal("§6[Alev Titanı] §aAKTİF! §7(5 Dakika)"));
                    }
                })
                .add();
    }

    private static void setPlayerScale(Player player, double scale) {
        AttributeInstance attr = player.getAttribute(Attributes.SCALE);
        if (attr != null) {
            attr.setBaseValue(scale);
        }
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ALEV_KILICI);
            event.accept(ALEV_KASKI);
            event.accept(ALEV_ZIRHI);
            event.accept(ALEV_PANTOLONU);
            event.accept(ALEV_BOTU);
            event.accept(KUCUK_CANTA);
            event.accept(ORTA_CANTA);
            event.accept(BUYUK_CANTA);
        }
    }

    public static class LightningPacket {}
    public static class MechTogglePacket {}

    @Mod.EventBusSubscriber(modid = MOD_ID)
    public static class CommonForgeEvents {
        @SubscribeEvent
        public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
            Player player = event.player;
            long now = player.level().getGameTime();
            UUID id = player.getUUID();

            // 1. Kılıç eldeyken minimum alev kıvılcımı (4 sn'de 1)
            if (player.getMainHandItem().is(ALEV_KILICI.get()) && now % 80 == 0 && player.level() instanceof ServerLevel sl) {
                Vec3 look = player.getLookAngle();
                sl.sendParticles(ParticleTypes.FLAME,
                        player.getX() + look.x * 0.7,
                        player.getY() + 1.15 + look.y * 0.4,
                        player.getZ() + look.z * 0.7,
                        1, 0.08, 0.08, 0.08, 0.005);
            }

            // 2. Tam Alev Lordu zırh seti bonusları
            boolean fullSet =
                    player.getItemBySlot(EquipmentSlot.HEAD).is(ALEV_KASKI.get()) &&
                    player.getItemBySlot(EquipmentSlot.CHEST).is(ALEV_ZIRHI.get()) &&
                    player.getItemBySlot(EquipmentSlot.LEGS).is(ALEV_PANTOLONU.get()) &&
                    player.getItemBySlot(EquipmentSlot.FEET).is(ALEV_BOTU.get());

            if (fullSet) {
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0, false, false, true));
                if (now % 100 == 0 && player.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.5, player.getZ(), 1, 0.2, 0.25, 0.2, 0.005);
                }
            }

            // 3. Alev Titanı (Mech) süresi ve güçleri
            long mechEnd = MECH_END.getOrDefault(id, 0L);
            boolean mechActive = mechEnd > now;
            if (mechActive) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 1, false, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 1, false, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0, false, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 40, 1, false, false, false));
                if (now % 20 == 0 && player.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.5, player.getZ(), 2, 0.4, 0.6, 0.4, 0.01);
                }
            } else if (mechEnd != 0L) {
                // Süre bitti -> normale dön
                MECH_END.remove(id);
                setPlayerScale(player, 1.0);
                player.sendSystemMessage(Component.literal("§7[Alev Titanı] §cSüre doldu!"));
            }

            // 4. Ağırlık Kontrolü ve Aşım Cezası
            double weight = getTotalWeight(player);
            double maxWeight = getMaxWeight(player);
            boolean overweight = weight > maxWeight;
            if (overweight) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false, true));
            }

            // 5. Actionbar (Bilgi Çubuğu) - Ağırlık + Yetenekler + Titan Sayacı
            if (now % 10 == 0) {
                long fbRem = Math.max(0L, FIREBALL_COOLDOWN_END.getOrDefault(id, 0L) - now);
                long ltRem = Math.max(0L, LIGHTNING_COOLDOWN_END.getOrDefault(id, 0L) - now);

                String weightColor = overweight ? "§c" : "§a";
                String weightText = String.format("%s%.1f/%.0fkg", weightColor, weight, maxWeight);
                String fbText = fbRem > 0 ? String.format("§c%dsn", (fbRem + 19) / 20) : "§aHAZIR";
                String ltText = ltRem > 0 ? String.format("§c%dsn", (ltRem + 19) / 20) : "§aHAZIR";

                String bar = "§fAğırlık: " + weightText + " §7| §6Top: " + fbText + " §7| §eYıldırım: " + ltText;
                if (mechActive) {
                    long mechSec = (mechEnd - now + 19) / 20;
                    bar += String.format(" §7| §6Titan: §e%d:%02d", mechSec / 60, mechSec % 60);
                }

                player.displayClientMessage(Component.literal(bar).withStyle(ChatFormatting.BOLD), true);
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

        public static final KeyMapping MECH_KEY = new KeyMapping(
                "key.alev.mech",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_C,
                "key.categories.alev"
        );

        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(LIGHTNING_KEY);
            event.register(MECH_KEY);
        }
    }

    @Mod.EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        private static boolean clientMechActive = false;

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                while (ClientModEvents.LIGHTNING_KEY.consumeClick()) {
                    NETWORK.send(new LightningPacket(), PacketDistributor.SERVER.noArg());
                }
                while (ClientModEvents.MECH_KEY.consumeClick()) {
                    NETWORK.send(new MechTogglePacket(), PacketDistributor.SERVER.noArg());
                    // Anında 3. şahıs / 1. şahıs kamera geçişi
                    clientMechActive = !clientMechActive;
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.options != null) {
                        mc.options.setCameraType(clientMechActive ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
                    }
                }
            }
        }
    }
}
