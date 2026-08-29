package com.kickmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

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
        PayloadTypeRegistry.serverboundPlay().register(KickPayload.ID, KickPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(KickPayload.ID,
                (payload, context) -> kick(context.player()));

        ServerPlayConnectionEvents.DISCONNECT.register(
                (handler, server) -> lastKickTick.remove(handler.player.getUUID()));
    }

    private static void kick(ServerPlayer player) {
        if (player.isSpectator()) return;

        ServerLevel level = player.level();

        int now = level.getServer().getTickCount();
        Integer last = lastKickTick.get(player.getUUID());
        if (last != null && now - last < COOLDOWN_TICKS) return;
        lastKickTick.put(player.getUUID(), now);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0f);
        Vec3 end = eye.add(look.scale(REACH));

        // Don't kick through walls: stop the ray at the first solid block.
        HitResult blockHit = player.pick(REACH, 1.0f, false);
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            end = blockHit.getLocation();
        }

        AABB search = player.getBoundingBox().expandTowards(look.scale(REACH)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                level, player, eye, end, search, EntitySelector.NO_SPECTATORS, 0.0f);

        if (hit == null) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6f, 1.6f);
            return;
        }

        Entity target = hit.getEntity();
        double yawRad = player.getYRot() * Mth.DEG_TO_RAD;
        double pushX = Mth.sin(yawRad);
        double pushZ = -Mth.cos(yawRad);

        if (target instanceof LivingEntity living) {
            DamageSource source = level.damageSources().playerAttack(player);
            living.hurtServer(level, source, DAMAGE);
            // knockback pushes away from (x, z), hence the negated look vector.
            // The trailing float is extra knockback (enchantment-style); we want none.
            living.knockback(KNOCKBACK, pushX, pushZ, source, 0.0f);
            living.push(0.0, LIFT, 0.0);
        } else {
            target.push(-pushX * KNOCKBACK * 0.5, LIFT, -pushZ * KNOCKBACK * 0.5);
        }
        target.hurtMarked = true;

        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0f, 0.8f);
    }
}
