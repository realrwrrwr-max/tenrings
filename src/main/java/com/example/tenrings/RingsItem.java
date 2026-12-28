package com.example.tenrings;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
    private static final String[] MODES = {"Tembakan Energi", "Lompatan", "Perisai", "Tarikan"};

    public RingsItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
        if (!(level instanceof ServerLevel world) || !(entity instanceof Player player)) return;
        if (!selected && player.getOffhandItem() != stack) return;
        if (player.tickCount % 5 != 0 || stack.getOrCreateTag().getInt("mode") != 2) return;
        if (!player.hasEffect(MobEffects.DAMAGE_RESISTANCE)) return;
        for (int lat = 0; lat < 4; lat++) {
            double h = lat * Math.PI / 8;
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                world.sendParticles(ParticleTypes.END_ROD, player.getX() + Math.cos(a) * Math.cos(h) * 2.2,
                        player.getY() + Math.sin(h) * 2.4, player.getZ() + Math.sin(a) * Math.cos(h) * 2.2, 1, 0, 0, 0, 0);
            }
        }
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
            return InteractionResultHolder.success(stack);
        }

        ServerLevel world = (ServerLevel) level;
        switch (mode) {
            case 0 -> blast(world, player);
            case 1 -> {
                Vec3 look = player.getLookAngle();
                player.setDeltaMovement(look.x * 1.8, look.y * 1.2 + 0.5, look.z * 1.8);
                player.hurtMarked = true;
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0));
            }
            case 2 -> {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 2));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 1));
                world.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 60, 1, 1, 1, 0.02);
            }
            default -> {
                for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(10), e -> e != player)) {
                    Vec3 pull = player.position().subtract(target.position()).normalize().scale(1.2);
                    target.setDeltaMovement(pull.x, 0.4, pull.z);
                    target.hurtMarked = true;
                }
            }
        }
        player.getCooldowns().addCooldown(this, mode == 2 ? 200 : 20);
        return InteractionResultHolder.success(stack);
    }

    private void blast(ServerLevel world, Player player) {
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        for (int i = 1; i <= 20; i++) {
            Vec3 p = start.add(look.scale(i));
            if (!world.getBlockState(net.minecraft.core.BlockPos.containing(p)).getCollisionShape(world,
                    net.minecraft.core.BlockPos.containing(p)).isEmpty()) break;
            world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 8, 0.15, 0.15, 0.15, 0.01);
            var hits = world.getEntitiesOfClass(LivingEntity.class,
                    new net.minecraft.world.phys.AABB(p, p).inflate(0.8), e -> e != player);
            if (!hits.isEmpty()) {
                LivingEntity target = hits.get(0);
                target.hurt(world.damageSources().playerAttack(player), 10.0F);
                target.knockback(1.5, -look.x, -look.z);
                break;
            }
        }
    }
}
