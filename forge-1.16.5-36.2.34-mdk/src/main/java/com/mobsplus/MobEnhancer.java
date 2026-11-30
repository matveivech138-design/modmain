package com.mobsplus;

import java.util.Collections;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.ai.attributes.Attribute;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.attributes.ModifiableAttributeInstance;
import net.minecraft.entity.monster.AbstractSkeletonEntity;
import net.minecraft.entity.monster.BlazeEntity;
import net.minecraft.entity.monster.CreeperEntity;
import net.minecraft.entity.monster.EndermanEntity;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.monster.ZombieEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.pathfinding.GroundPathNavigator;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Усиливает враждебных мобов при появлении в мире:
 * здоровье, скорость, броня, оружие, зачарования + подключает свои AI-цели.
 */
public class MobEnhancer {
    private static final String TAG = "mobsplus_enhanced";
    private static final UUID HEALTH_ID = UUID.fromString("5b7f1c1e-3d1a-4a0e-9a54-0c6f2a1d7e01");
    private static final UUID SPEED_ID = UUID.fromString("5b7f1c1e-3d1a-4a0e-9a54-0c6f2a1d7e02");

    private static final EquipmentSlotType[] ARMOR_SLOTS = {
            EquipmentSlotType.HEAD, EquipmentSlotType.CHEST, EquipmentSlotType.LEGS, EquipmentSlotType.FEET
    };

    // тиры: кожа, золото, кольчуга, железо, алмаз
    private static final Item[][] ARMOR = {
            {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS},
            {Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS},
            {Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS},
            {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS},
            {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS}
    };
    private static final int[] TIER_WEIGHTS = {35, 25, 20, 15, 5};

    // дубликаты = больший вес
    private static final Item[] TOOLS = {
            Items.WOODEN_SWORD, Items.STONE_SWORD, Items.STONE_SWORD, Items.IRON_SWORD, Items.IRON_SWORD,
            Items.STONE_AXE, Items.IRON_AXE, Items.IRON_SHOVEL, Items.IRON_PICKAXE, Items.DIAMOND_SWORD
    };

    private final Set<MobEntity> patched = Collections.newSetFromMap(new WeakHashMap<>());

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isClientSide) return;
        Entity entity = event.getEntity();
        if (!(entity instanceof MonsterEntity)) return;
        MonsterEntity mob = (MonsterEntity) entity;

        patchGoals(mob);

        CompoundNBT data = mob.getPersistentData();
        if (data.getBoolean(TAG)) return;
        data.putBoolean(TAG, true);
        enhance(mob);
    }

    // ------------------------------------------------------------------ AI

    private void patchGoals(MonsterEntity mob) {
        if (!patched.add(mob)) return;
        MobsPlusConfig.Common c = MobsPlusConfig.COMMON;

        if (c.hearingEnabled.get()) {
            mob.targetSelector.addGoal(2, new NoiseTargetGoal(mob));
            mob.goalSelector.addGoal(3, new NoiseSeekGoal(mob));
        }
        if (c.breakingEnabled.get() && canBreakBlocks(mob)) {
            ((GroundPathNavigator) mob.getNavigator()).setBreakDoors(true);
            mob.goalSelector.addGoal(1, new BreakBlocksGoal(mob));
        }
    }

    private static boolean canBreakBlocks(MonsterEntity mob) {
        if (mob instanceof CreeperEntity || mob instanceof EndermanEntity || mob instanceof BlazeEntity) {
            return false;
        }
        return mob.getNavigator() instanceof GroundPathNavigator;
    }

    // --------------------------------------------------------------- статы

    private void enhance(MonsterEntity mob) {
        MobsPlusConfig.Common c = MobsPlusConfig.COMMON;
        Random r = mob.getRNG();

        // здоровье
        double mult = range(r, c.healthMin.get(), c.healthMax.get());
        addModifier(mob, Attributes.MAX_HEALTH, HEALTH_ID, "Mobs Plus health", mult - 1.0D);
        mob.setHealth(mob.getMaxHealth());

        // скорость: часть мобов быстрее, часть медленнее, остальные как в ванили
        double roll = r.nextDouble();
        double speed = 1.0D;
        if (roll < c.fastChance.get()) {
            speed = range(r, c.fastSpeedMin.get(), c.fastSpeedMax.get());
        } else if (roll < c.fastChance.get() + c.slowChance.get()) {
            speed = range(r, c.slowSpeedMin.get(), c.slowSpeedMax.get());
        }
        if (speed != 1.0D) {
            addModifier(mob, Attributes.MOVEMENT_SPEED, SPEED_ID, "Mobs Plus speed", speed - 1.0D);
        }

        giveGear(mob, r);
    }

    private static void addModifier(MonsterEntity mob, Attribute attribute, UUID id, String name, double amount) {
        ModifiableAttributeInstance instance = mob.getAttribute(attribute).orElse(null);
        if (instance == null || instance.getModifier(id) != null) return;
        instance.applyModifier(
                new AttributeModifier(id, name, amount, AttributeModifier.Operation.MULTIPLY_BASE));
    }

    private static double range(Random r, double a, double b) {
        double lo = Math.min(a, b);
        double hi = Math.max(a, b);
        return lo + r.nextDouble() * (hi - lo);
    }

    // ------------------------------------------------------------ снаряжение

    private void giveGear(MonsterEntity mob, Random r) {
        MobsPlusConfig.Common c = MobsPlusConfig.COMMON;
        boolean zombie = mob instanceof ZombieEntity;
        boolean skeleton = mob instanceof AbstractSkeletonEntity;
        if (!zombie && !skeleton) return;

        // броня: один тир на моба, каждый слот выпадает отдельно
        int tier = pickTier(r);
        for (int i = 0; i < ARMOR_SLOTS.length; i++) {
            if (r.nextDouble() >= c.armorChance.get()) continue;
            EquipmentSlotType slot = ARMOR_SLOTS[i];
            if (!mob.getItemStackFromSlot(slot).isEmpty()) continue;
            ItemStack stack = new ItemStack(ARMOR[tier][i]);
            maybeEnchant(stack, r);
            mob.setItemStackToSlot(slot, stack);
        }

        if (zombie) {
            // оружие/инструмент в руку
            if (mob.getHeldItemMainhand().isEmpty() && r.nextDouble() < c.toolChance.get()) {
                ItemStack tool = new ItemStack(TOOLS[r.nextInt(TOOLS.length)]);
                maybeEnchant(tool, r);
                mob.setItemStackToSlot(EquipmentSlotType.MAINHAND, tool);
            }
        } else {
            // скелет: зачаровываем то, что у него уже есть в руке (лук / меч)
            ItemStack held = mob.getHeldItemMainhand();
            if (!held.isEmpty() && !held.isEnchanted()) {
                maybeEnchant(held, r);
            }
        }
    }

    private static int pickTier(Random r) {
        int total = 0;
        for (int w : TIER_WEIGHTS) total += w;
        int roll = r.nextInt(total);
        for (int i = 0; i < TIER_WEIGHTS.length; i++) {
            roll -= TIER_WEIGHTS[i];
            if (roll < 0) return i;
        }
        return 0;
    }

    private static void maybeEnchant(ItemStack stack, Random r) {
        MobsPlusConfig.Common c = MobsPlusConfig.COMMON;
        if (r.nextDouble() >= c.enchantChance.get()) return;
        int lo = Math.min(c.enchantMinLevel.get(), c.enchantMaxLevel.get());
        int hi = Math.max(c.enchantMinLevel.get(), c.enchantMaxLevel.get());
        int level = lo + r.nextInt(hi - lo + 1);
        EnchantmentHelper.addRandomEnchantment(r, stack, level, false);
    }
}
