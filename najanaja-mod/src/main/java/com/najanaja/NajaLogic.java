package com.najanaja;

import java.util.List;
import java.util.Set;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/** Toda la logica del mod. Los AJUSTES estan arriba por si quieres cambiarlos. */
public final class NajaLogic {

    // ===================== AJUSTES =====================
    /** Probabilidad de que un aldeano NAZCA ñaja ñaja (0.08 = 8%). */
    public static final float NAJA_CHANCE = 0.08f;
    /** Radio (bloques) en el que se considera que "conviven". */
    public static final double RADIUS = 32.0;
    /** 3 dias de Minecraft en ticks (24000 por dia). */
    public static final long DAYS_3 = 72000L;
    /** Alza de precios: 1 = +100% (precio x2), 2 = +200% (x3)... */
    public static final int HIKE_EXTRA_FACTOR = 1;
    /** Objetos que NUNCA saldran en los tratos al azar. */
    private static final Set<String> BLACKLIST = Set.of(
            "minecraft:air", "minecraft:debug_stick", "minecraft:knowledge_book");

    // ===================== CLAVES NBT =====================
    public static final String K_ROLLED = "NajaRolled";
    public static final String K_NAJA = "NajaNaja";
    public static final String K_EXPOSURE = "NajaExposure";
    public static final String K_LAST_CHECK = "NajaLastCheck";
    public static final String K_LAST_NEAR = "NajaLastNear";
    public static final String K_INFECTED = "NajaInfected";
    public static final String K_RANDOMIZED = "NajaRandomized";
    public static final String K_ORIG = "NajaOrig";
    public static final String K_PROF = "NajaProf";
    public static final String K_HIKE = "NajaHikeUntil";

    private static List<Item> pool;

    private NajaLogic() {
    }

    public static boolean isNaja(Villager v) {
        return v.getPersistentData().getBoolean(K_NAJA);
    }

    public static boolean isInfected(Villager v) {
        return v.getPersistentData().getBoolean(K_INFECTED);
    }

    private static boolean hasJob(Villager v) {
        VillagerProfession p = v.getVillagerData().getProfession();
        return p != VillagerProfession.NONE && p != VillagerProfession.NITWIT;
    }

    private static String professionId(Villager v) {
        ResourceLocation key = ForgeRegistries.VILLAGER_PROFESSIONS.getKey(v.getVillagerData().getProfession());
        return key == null ? "" : key.toString();
    }

    // ===================== NACIMIENTO =====================
    /** Se tira UNA sola vez por aldeano: nace ñaja ñaja o no. Nunca se "contagia" ni se adquiere despues. */
    public static void rollBirth(Villager v) {
        CompoundTag d = v.getPersistentData();
        if (d.getBoolean(K_ROLLED)) {
            return;
        }
        d.putBoolean(K_ROLLED, true);
        if (v.getRandom().nextFloat() < NAJA_CHANCE) {
            d.putBoolean(K_NAJA, true);
        }
    }

    // ===================== OBJETO AL AZAR =====================
    /** Dado justo: todos los objetos registrados (vanilla + mods, huevos incluidos) tienen la misma probabilidad. */
    public static ItemStack randomStack(RandomSource random) {
        if (pool == null) {
            pool = ForgeRegistries.ITEMS.getValues().stream()
                    .filter(i -> i != Items.AIR)
                    .filter(i -> {
                        ResourceLocation k = ForgeRegistries.ITEMS.getKey(i);
                        return k != null && !BLACKLIST.contains(k.toString());
                    })
                    .toList();
        }
        return pool.get(random.nextInt(pool.size())).getDefaultInstance();
    }

    // ===================== CONTAMINACION =====================
    public static void infect(Villager v, long now) {
        CompoundTag d = v.getPersistentData();
        d.putBoolean(K_INFECTED, true);
        d.putLong(K_LAST_NEAR, now);
        if (v.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.WITCH, v.getX(), v.getY() + 1.5, v.getZ(), 15, 0.4, 0.4, 0.4, 0.05);
        }
    }

    /** Cambia por objetos al azar los resultados de los tratos "utiles" (los que no dan esmeraldas). */
    public static void randomizeNewOffers(Villager v) {
        if (!hasJob(v)) {
            return;
        }
        CompoundTag d = v.getPersistentData();
        MerchantOffers offers = v.getOffers();
        int start = d.getInt(K_RANDOMIZED);
        ListTag orig = d.getList(K_ORIG, Tag.TAG_COMPOUND);
        String prof = professionId(v);
        if (!prof.equals(d.getString(K_PROF)) || offers.size() < start) {
            // cambio de oficio: la lista de tratos se reinicio
            start = 0;
            orig = new ListTag();
            d.putString(K_PROF, prof);
        }
        for (int i = start; i < offers.size(); i++) {
            MerchantOffer offer = offers.get(i);
            CompoundTag tag = offer.createTag();
            ItemStack original = ItemStack.of(tag.getCompound("sell"));
            if (original.is(Items.EMERALD)) {
                continue;
            }
            CompoundTag saved = new CompoundTag();
            saved.putInt("Index", i);
            saved.put("Item", tag.getCompound("sell").copy());
            orig.add(saved);
            tag.put("sell", randomStack(v.getRandom()).save(new CompoundTag()));
            offers.set(i, new MerchantOffer(tag));
        }
        d.put(K_ORIG, orig);
        d.putInt(K_RANDOMIZED, offers.size());
    }

    /** Devuelve al aldeano a "modo estandar": tratos originales y sin contaminacion. */
    public static void restore(Villager v) {
        CompoundTag d = v.getPersistentData();
        ListTag orig = d.getList(K_ORIG, Tag.TAG_COMPOUND);
        if (!orig.isEmpty() && hasJob(v)) {
            MerchantOffers offers = v.getOffers();
            for (int k = 0; k < orig.size(); k++) {
                CompoundTag saved = orig.getCompound(k);
                int idx = saved.getInt("Index");
                if (idx >= 0 && idx < offers.size()) {
                    CompoundTag tag = offers.get(idx).createTag();
                    tag.put("sell", saved.getCompound("Item").copy());
                    offers.set(idx, new MerchantOffer(tag));
                }
            }
        }
        d.remove(K_INFECTED);
        d.remove(K_RANDOMIZED);
        d.remove(K_ORIG);
        d.remove(K_PROF);
        d.remove(K_EXPOSURE);
        d.remove(K_LAST_NEAR);
        if (v.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, v.getX(), v.getY() + 1.5, v.getZ(), 10, 0.4, 0.4, 0.4, 0.05);
        }
    }

    /** Se llama 1 vez por segundo por cada aldeano (que no sea ñaja ñaja). */
    public static void tick(Villager v) {
        if (isNaja(v)) {
            return;
        }
        Level level = v.level();
        CompoundTag d = v.getPersistentData();
        long now = level.getDayTime();
        long last = d.getLong(K_LAST_CHECK);
        long delta = now - last;
        if (last == 0L || delta <= 0L || delta > 24000L) {
            delta = 20L;
        }
        d.putLong(K_LAST_CHECK, now);

        boolean najaNear = !level.getEntitiesOfClass(Villager.class, v.getBoundingBox().inflate(RADIUS),
                other -> other != v && other.isAlive() && isNaja(other)).isEmpty();
        boolean infected = d.getBoolean(K_INFECTED);

        if (najaNear) {
            d.putLong(K_LAST_NEAR, now);
            if (!infected) {
                long exposure = d.getLong(K_EXPOSURE) + delta;
                d.putLong(K_EXPOSURE, exposure);
                if (exposure >= DAYS_3) {
                    infect(v, now);
                    infected = true;
                }
            }
        } else {
            long lastNear = d.getLong(K_LAST_NEAR);
            // 3 dias sin ningun ñaja ñaja cerca: todo vuelve a "modo estandar"
            if (lastNear != 0L && now - lastNear >= DAYS_3) {
                if (infected) {
                    restore(v);
                    infected = false;
                } else {
                    d.remove(K_EXPOSURE);
                    d.remove(K_LAST_NEAR);
                }
            }
        }
        if (infected) {
            randomizeNewOffers(v);
        }
    }

    // ===================== ALZA DE PRECIOS =====================
    public static void startHike(ServerPlayer player, long endDayTime) {
        CompoundTag d = player.getPersistentData();
        d.putLong(K_HIKE, Math.max(d.getLong(K_HIKE), endDayTime));
        player.sendSystemMessage(Component.translatable("message.najanaja.hike_start"));
    }
}
