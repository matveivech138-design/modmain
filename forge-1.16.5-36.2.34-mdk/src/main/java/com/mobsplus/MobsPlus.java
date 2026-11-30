package com.mobsplus;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

@Mod(MobsPlus.MODID)
public class MobsPlus {
    public static final String MODID = "mobsplus";

    public MobsPlus() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, MobsPlusConfig.SPEC);
        MinecraftForge.EVENT_BUS.register(new MobEnhancer());
        MinecraftForge.EVENT_BUS.register(new NoiseEvents());
    }
}
