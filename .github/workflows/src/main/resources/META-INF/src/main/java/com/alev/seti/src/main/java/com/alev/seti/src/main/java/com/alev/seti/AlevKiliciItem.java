package com.alev.seti;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class AlevKiliciItem extends SwordItem {
    public AlevKiliciItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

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
}
