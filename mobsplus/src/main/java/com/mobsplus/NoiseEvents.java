package com.mobsplus;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;

/** Превращает действия игрока в шум. */
public class NoiseEvents {
    private final Map<UUID, Vector3d> lastPos = new HashMap<>();

    /** Шаги: стоящий на месте игрок молчит, бег громче ходьбы, подкрадывание тише всего. */
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) return;
        PlayerEntity player = event.player;
        if (player.ticksExisted % 10 != 0) return;

        Vector3d now = player.getPositionVec();
        Vector3d prev = lastPos.put(player.getUniqueID(), now);
        if (prev == null) return;

        double dx = now.x - prev.x;
        double dz = now.z - prev.z;
        if (Math.sqrt(dx * dx + dz * dz) < 0.1D) return;
        if (player.isPassenger() || player.isElytraFlying()) return;
        if (!player.isOnGround() && !player.isInWater()) return;

        MobsPlusConfig.Common c = MobsPlusConfig.COMMON;
        double loudness;
        if (player.isSneaking()) {
            loudness = c.sneakLoudness.get();
        } else if (player.isSprinting() || player.isSwimming()) {
            loudness = c.sprintLoudness.get();
        } else {
            loudness = c.walkLoudness.get();
        }
        NoiseSystem.emit(player, now, loudness);
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        lastPos.remove(event.getPlayer().getUniqueID());
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        PlayerEntity player = event.getPlayer();
        if (player == null || player.world.isRemote) return;
        NoiseSystem.emit(player, Vector3d.copyCentered(event.getPos()), MobsPlusConfig.COMMON.breakLoudness.get());
    }

    @SubscribeEvent
    public void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof PlayerEntity)) return;
        PlayerEntity player = (PlayerEntity) event.getEntity();
        if (player.world.isRemote) return;
        NoiseSystem.emit(player, Vector3d.copyCentered(event.getPos()), MobsPlusConfig.COMMON.placeLoudness.get());
    }

    @SubscribeEvent
    public void onFall(LivingFallEvent event) {
        if (!(event.getEntityLiving() instanceof PlayerEntity)) return;
        PlayerEntity player = (PlayerEntity) event.getEntityLiving();
        if (player.world.isRemote || event.getDistance() < 2.0F) return;
        NoiseSystem.emit(player, player.getPositionVec(), MobsPlusConfig.COMMON.landLoudness.get());
    }

    @SubscribeEvent
    public void onHurt(LivingHurtEvent event) {
        if (!(event.getEntityLiving() instanceof PlayerEntity)) return;
        PlayerEntity player = (PlayerEntity) event.getEntityLiving();
        if (player.world.isRemote) return;
        NoiseSystem.emit(player, player.getPositionVec(), MobsPlusConfig.COMMON.hurtLoudness.get());
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent event) {
        PlayerEntity player = event.getPlayer();
        if (player.world.isRemote) return;
        NoiseSystem.emit(player, player.getPositionVec(), MobsPlusConfig.COMMON.attackLoudness.get());
    }
}
