package com.mobsplus;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.entity.MobEntity;
import net.minecraft.util.math.vector.Vector3d;

/** Запоминает, откуда моб в последний раз услышал игрока. */
public final class NoiseMemory {
    private static final Map<MobEntity, Entry> MEMORY = new WeakHashMap<>();

    private NoiseMemory() {
    }

    public static final class Entry {
        public final Vector3d pos;
        public final UUID player;
        public final long expires;

        Entry(Vector3d pos, UUID player, long expires) {
            this.pos = pos;
            this.player = player;
            this.expires = expires;
        }
    }

    public static void remember(MobEntity mob, UUID player, Vector3d pos, long expires) {
        MEMORY.put(mob, new Entry(pos, player, expires));
    }

    /** Возвращает актуальное воспоминание или null, если оно устарело. */
    public static Entry get(MobEntity mob) {
        Entry entry = MEMORY.get(mob);
        if (entry == null) return null;
        if (mob.world.getGameTime() >= entry.expires) {
            MEMORY.remove(mob);
            return null;
        }
        return entry;
    }
}
