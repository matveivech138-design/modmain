package com.mobsplus;

import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public class MobsPlusConfig {
    public static final Common COMMON;
    public static final ForgeConfigSpec SPEC;

    static {
        Pair<Common, ForgeConfigSpec> pair = new ForgeConfigSpec.Builder().configure(Common::new);
        COMMON = pair.getLeft();
        SPEC = pair.getRight();
    }

    public static class Common {
        // --- stats ---
        public final ForgeConfigSpec.DoubleValue healthMin;
        public final ForgeConfigSpec.DoubleValue healthMax;
        public final ForgeConfigSpec.DoubleValue fastChance;
        public final ForgeConfigSpec.DoubleValue fastSpeedMin;
        public final ForgeConfigSpec.DoubleValue fastSpeedMax;
        public final ForgeConfigSpec.DoubleValue slowChance;
        public final ForgeConfigSpec.DoubleValue slowSpeedMin;
        public final ForgeConfigSpec.DoubleValue slowSpeedMax;

        // --- gear ---
        public final ForgeConfigSpec.DoubleValue armorChance;
        public final ForgeConfigSpec.DoubleValue toolChance;
        public final ForgeConfigSpec.DoubleValue enchantChance;
        public final ForgeConfigSpec.IntValue enchantMinLevel;
        public final ForgeConfigSpec.IntValue enchantMaxLevel;

        // --- hearing ---
        public final ForgeConfigSpec.BooleanValue hearingEnabled;
        public final ForgeConfigSpec.DoubleValue hearingMultiplier;
        public final ForgeConfigSpec.DoubleValue maxHearingDistance;
        public final ForgeConfigSpec.IntValue memorySeconds;
        public final ForgeConfigSpec.DoubleValue directTargetDistance;
        public final ForgeConfigSpec.DoubleValue investigateSpeed;
        public final ForgeConfigSpec.DoubleValue sneakLoudness;
        public final ForgeConfigSpec.DoubleValue walkLoudness;
        public final ForgeConfigSpec.DoubleValue sprintLoudness;
        public final ForgeConfigSpec.DoubleValue landLoudness;
        public final ForgeConfigSpec.DoubleValue breakLoudness;
        public final ForgeConfigSpec.DoubleValue placeLoudness;
        public final ForgeConfigSpec.DoubleValue hurtLoudness;
        public final ForgeConfigSpec.DoubleValue attackLoudness;

        // --- breaking ---
        public final ForgeConfigSpec.BooleanValue breakingEnabled;
        public final ForgeConfigSpec.DoubleValue maxBlockHardness;
        public final ForgeConfigSpec.IntValue doorBreakTicks;
        public final ForgeConfigSpec.IntValue ticksPerHardness;
        public final ForgeConfigSpec.BooleanValue breakIronDoors;
        public final ForgeConfigSpec.BooleanValue dropItems;

        Common(ForgeConfigSpec.Builder b) {
            b.push("stats");
            healthMin = b.comment("Min health multiplier (1.0 = vanilla)")
                    .defineInRange("healthMultiplierMin", 1.5D, 1.0D, 50.0D);
            healthMax = b.comment("Max health multiplier")
                    .defineInRange("healthMultiplierMax", 2.5D, 1.0D, 50.0D);
            fastChance = b.comment("Chance that a mob is faster than vanilla")
                    .defineInRange("fastChance", 0.25D, 0.0D, 1.0D);
            fastSpeedMin = b.defineInRange("fastSpeedMin", 1.1D, 1.0D, 5.0D);
            fastSpeedMax = b.defineInRange("fastSpeedMax", 1.5D, 1.0D, 5.0D);
            slowChance = b.comment("Chance that a mob is slower than vanilla")
                    .defineInRange("slowChance", 0.25D, 0.0D, 1.0D);
            slowSpeedMin = b.defineInRange("slowSpeedMin", 0.6D, 0.1D, 1.0D);
            slowSpeedMax = b.defineInRange("slowSpeedMax", 0.9D, 0.1D, 1.0D);
            b.pop();

            b.push("gear");
            armorChance = b.comment("Chance per armor slot (zombies and skeletons)")
                    .defineInRange("armorChance", 0.35D, 0.0D, 1.0D);
            toolChance = b.comment("Chance that a zombie gets a weapon/tool")
                    .defineInRange("toolChance", 0.35D, 0.0D, 1.0D);
            enchantChance = b.comment("Chance that each item is enchanted")
                    .defineInRange("enchantChance", 0.30D, 0.0D, 1.0D);
            enchantMinLevel = b.defineInRange("enchantMinLevel", 5, 1, 60);
            enchantMaxLevel = b.defineInRange("enchantMaxLevel", 30, 1, 60);
            b.pop();

            b.push("hearing");
            hearingEnabled = b.define("enabled", true);
            hearingMultiplier = b.comment("Hearing range = follow range (vision) * this value")
                    .defineInRange("hearingMultiplier", 2.0D, 1.0D, 10.0D);
            maxHearingDistance = b.comment("Hard cap for hearing range in blocks")
                    .defineInRange("maxHearingDistance", 96.0D, 8.0D, 256.0D);
            memorySeconds = b.comment("How long a mob remembers a sound")
                    .defineInRange("memorySeconds", 8, 1, 120);
            directTargetDistance = b.comment("If the heard player is closer than this, the mob attacks even without seeing him")
                    .defineInRange("directTargetDistance", 10.0D, 2.0D, 64.0D);
            investigateSpeed = b.comment("Speed multiplier while walking to a sound")
                    .defineInRange("investigateSpeed", 1.0D, 0.3D, 3.0D);
            sneakLoudness = b.comment("Loudness (fraction of max hearing range) of each noise")
                    .defineInRange("sneakLoudness", 0.10D, 0.0D, 1.0D);
            walkLoudness = b.defineInRange("walkLoudness", 0.30D, 0.0D, 1.0D);
            sprintLoudness = b.defineInRange("sprintLoudness", 0.60D, 0.0D, 1.0D);
            landLoudness = b.defineInRange("landLoudness", 0.50D, 0.0D, 1.0D);
            breakLoudness = b.defineInRange("breakBlockLoudness", 0.70D, 0.0D, 1.0D);
            placeLoudness = b.defineInRange("placeBlockLoudness", 0.50D, 0.0D, 1.0D);
            hurtLoudness = b.defineInRange("hurtLoudness", 0.80D, 0.0D, 1.0D);
            attackLoudness = b.defineInRange("attackLoudness", 0.60D, 0.0D, 1.0D);
            b.pop();

            b.push("breaking");
            breakingEnabled = b.define("enabled", true);
            maxBlockHardness = b.comment("Mobs break blocks with hardness up to this value (dirt 0.5, glass 0.3, wool 0.8)")
                    .defineInRange("maxBlockHardness", 1.0D, 0.0D, 5.0D);
            doorBreakTicks = b.comment("Ticks to break a wooden door (vanilla ~240, 20 ticks = 1 second)")
                    .defineInRange("doorBreakTicks", 60, 5, 1200);
            ticksPerHardness = b.comment("Ticks to break other blocks per 1.0 hardness")
                    .defineInRange("ticksPerHardness", 40, 5, 400);
            breakIronDoors = b.define("breakIronDoors", false);
            dropItems = b.comment("Broken blocks drop items")
                    .define("dropItems", false);
            b.pop();
        }
    }
}
