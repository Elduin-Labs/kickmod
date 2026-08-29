package com.kickmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.server.world.ServerWorld;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class KickMod implements ModInitializer {
    public static final String MOD_ID = "kickmod";

    /** How far the foot reaches, in blocks. Slightly shorter than a punch. */
    private static final double REACH = 3.0;
    /** Ticks between kicks. */
    private static final int COOLDOWN_TICKS = 12;
    /** Chip damage — the kick is for shoving, not killing. */
    private static final float DAMAGE = 1.0f;
    /** Horizontal shove, in vanilla knockback units (a sword's is 0.4). */
    private static final double KNOCKBACK = 1.4;
    /** Upward pop, so kicked targets skid instead of sliding. */
    private static final double LIFT = 0.35;

    private static final Map<UUID, Integer> lastKickTick = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(KickPayload.ID, KickPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(KickPayload.ID,
                (payload, context) -> kick(context.player()));

        ServerPlayConnectionEvents.DISCONNECT.register(
                (handler, server) -> lastKickTick.remove(handler.player.getUuid()));
    }

    private static void kick(ServerPlayerEntity player) {
        if (player.isSpectator()) return;

        ServerWorld world = player.getEntityWorld();

        int now = world.getServer().getTicks();
        Integer last = lastKickTick.get(player.getUuid());
        if (last != null && now - last < COOLDOWN_TICKS) return;
        lastKickTick.put(player.getUuid(), now);

        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0f);
        Vec3d end = eye.add(look.multiply(REACH));

        // Don't kick through walls: stop the ray at the first solid block.
        HitResult blockHit = player.raycast(REACH, 1.0f, false);
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            end = blockHit.getPos();
        }

        Box search = player.getBoundingBox().stretch(look.multiply(REACH)).expand(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityCollision(
                world, player, eye, end, search, EntityPredicates.EXCEPT_SPECTATOR, 0.0f);

        if (hit == null) {
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.6f, 1.6f);
            return;
        }

        Entity target = hit.getEntity();
        double yawRad = player.getYaw() * MathHelper.RADIANS_PER_DEGREE;
        double pushX = MathHelper.sin((float) yawRad);
        double pushZ = -MathHelper.cos((float) yawRad);

        if (target instanceof LivingEntity living) {
            living.damage(world, world.getDamageSources().playerAttack(player), DAMAGE);
            // takeKnockback pushes away from (x, z), hence the negated look vector.
            living.takeKnockback(KNOCKBACK, pushX, pushZ);
            living.addVelocity(0.0, LIFT, 0.0);
        } else {
            target.addVelocity(-pushX * KNOCKBACK * 0.5, LIFT, -pushZ * KNOCKBACK * 0.5);
        }
        target.velocityDirty = true;

        world.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.PLAYERS, 1.0f, 0.8f);
    }
}
