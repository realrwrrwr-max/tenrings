package com.example.tenrings;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = "tenrings")
public class RingAttacks {
    private static class Shot {
        ItemEntity ring; Player owner; Vec3 speed; int age;
    }
    private static class Slam {
        Player player; int age;
    }
    private static final List<Shot> SHOTS = new ArrayList<>();
    private static final List<Slam> SLAMS = new ArrayList<>();
    private static int counter;

    static void shoot(ServerLevel world, Player owner, Vec3 direction) {
        ItemStack stack = new ItemStack(TenRings.GOLD_RING.get());
        stack.getOrCreateTag().putInt("id", counter++);
        Vec3 start = owner.getEyePosition().add(direction.scale(1.2)).add(0, -0.4, 0);
        Shot shot = new Shot();
        shot.owner = owner;
        shot.speed = direction.scale(1.2);
        shot.ring = new ItemEntity(world, start.x, start.y, start.z, stack, 0, 0, 0);
        shot.ring.setNoGravity(true);
        shot.ring.setNeverPickUp();
        shot.ring.setDeltaMovement(shot.speed);
        world.addFreshEntity(shot.ring);
        SHOTS.add(shot);
    }

    static void slam(Player player) {
        Slam slam = new Slam();
        slam.player = player;
        SLAMS.add(slam);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel world)) return;

        SHOTS.removeIf(shot -> {
            if (shot.ring.level() != world) return false;
            if (shot.ring.isRemoved()) return true;
            Vec3 from = shot.ring.position();
            Vec3 to = from.add(shot.speed);
            boolean wall = world.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, shot.ring)).getType() != HitResult.Type.MISS;
            var hits = world.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(0.6), e -> e != shot.owner);
            world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, from.x, from.y + 0.2, from.z, 4, 0.1, 0.1, 0.1, 0.01);
            if (wall || !hits.isEmpty()) {
                for (LivingEntity target : hits) target.hurt(world.damageSources().playerAttack(shot.owner), 20.0F);
                world.explode(shot.owner, from.x, from.y, from.z, 2.0F, Level.ExplosionInteraction.TNT);
                shot.ring.discard();
                return true;
            }
            shot.ring.setDeltaMovement(shot.speed);
            shot.ring.hasImpulse = true;
            if (++shot.age > 30) {
                shot.ring.discard();
                return true;
            }
            return false;
        });

        SLAMS.removeIf(slam -> {
            Player player = slam.player;
            if (player.level() != world) return false;
            if (!player.isAlive() || ++slam.age > 100) return true;
            player.resetFallDistance();
            if (slam.age == 10) {
                player.setDeltaMovement(0, -2.5, 0);
                player.hurtMarked = true;
            }
            if (slam.age <= 10 || !player.onGround()) return false;
            for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(7), e -> e != player)) {
                target.hurt(world.damageSources().playerAttack(player), 24.0F);
                target.knockback(2.0, player.getX() - target.getX(), player.getZ() - target.getZ());
            }
            for (int r = 1; r <= 7; r++) {
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12;
                    world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX() + Math.cos(a) * r,
                            player.getY() + 0.2, player.getZ() + Math.sin(a) * r, 1, 0, 0.1, 0, 0.02);
                }
            }
            world.explode(player, player.getX(), player.getY(), player.getZ(), 3.0F, Level.ExplosionInteraction.TNT);
            return true;
        });
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        SHOTS.clear();
        SLAMS.clear();
    }
}
