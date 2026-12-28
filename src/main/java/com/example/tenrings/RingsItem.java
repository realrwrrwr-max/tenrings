package com.example.tenrings;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class RingsItem extends Item {
    private static final String[] MODES = {"Tembakan Gelang", "Lompatan", "Perisai", "Tarikan", "Hujan Gelang", "Hantaman Tanah"};
    private static final int[] COOLDOWNS = {15, 20, 200, 30, 60, 80};

    public RingsItem(Properties properties) {
        super(properties);
    }

    private static void sound(Level level, Player player, SoundEvent sound, float pitch) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);

        int mode = stack.getOrCreateTag().getInt("mode");
        if (player.isShiftKeyDown()) {
            mode = (mode + 1) % MODES.length;
            stack.getOrCreateTag().putInt("mode", mode);
            player.displayClientMessage(Component.literal("Jurus: " + MODES[mode]), true);
            sound(level, player, SoundEvents.TRIDENT_RETURN, 1.4F);
            return InteractionResultHolder.success(stack);
        }

        ServerLevel world = (ServerLevel) level;
        Vec3 look = player.getLookAngle();
        switch (mode) {
            case 0 -> {
                RingAttacks.shoot(world, player, look);
                sound(level, player, SoundEvents.TRIDENT_THROW, 0.8F);
            }
            case 1 -> {
                player.setDeltaMovement(look.x * 2.0, look.y * 1.3 + 0.5, look.z * 2.0);
                player.hurtMarked = true;
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0));
                sound(level, player, SoundEvents.TRIDENT_RIPTIDE_3, 1.0F);
            }
            case 2 -> {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 3));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 2));
                sound(level, player, SoundEvents.BEACON_ACTIVATE, 1.2F);
            }
            case 3 -> {
                for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(12), e -> e != player)) {
                    Vec3 from = target.position().add(0, target.getBbHeight() / 2, 0);
                    Vec3 gap = player.position().add(0, 1, 0).subtract(from);
                    for (int i = 0; i < 12; i++) {
                        Vec3 p = from.add(gap.scale(i / 12.0));
                        world.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0);
                    }
                    Vec3 pull = gap.normalize().scale(1.3);
                    target.setDeltaMovement(pull.x, 0.4, pull.z);
                    target.hurtMarked = true;
                    target.hurt(world.damageSources().playerAttack(player), 6.0F);
                }
                sound(level, player, SoundEvents.TRIDENT_RIPTIDE_1, 0.7F);
            }
            case 4 -> {
                for (int i = 0; i < 10; i++) {
                    float yaw = player.getYRot() + (i - 4.5F) * 6;
                    RingAttacks.shoot(world, player, Vec3.directionFromRotation(player.getXRot(), yaw));
                }
                sound(level, player, SoundEvents.TRIDENT_THUNDER, 1.3F);
            }
            default -> {
                player.setDeltaMovement(0, 1.3, 0);
                player.hurtMarked = true;
                RingAttacks.slam(player);
                sound(level, player, SoundEvents.TRIDENT_RIPTIDE_2, 0.6F);
            }
        }
        player.getCooldowns().addCooldown(this, COOLDOWNS[mode % COOLDOWNS.length]);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
        if (!(level instanceof ServerLevel world) || !(entity instanceof Player player)) return;
        if (player.tickCount % 5 != 0 || stack.getOrCreateTag().getInt("mode") != 2) return;
        if (!(selected || player.getOffhandItem() == stack) || !player.hasEffect(MobEffects.DAMAGE_RESISTANCE)) return;
        for (int lat = 0; lat < 4; lat++) {
            double h = lat * Math.PI / 8;
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                world.sendParticles(ParticleTypes.END_ROD, player.getX() + Math.cos(a) * Math.cos(h) * 2.2,
                        player.getY() + Math.sin(h) * 2.4, player.getZ() + Math.sin(a) * Math.cos(h) * 2.2, 1, 0, 0, 0, 0);
            }
        }
    }
}
