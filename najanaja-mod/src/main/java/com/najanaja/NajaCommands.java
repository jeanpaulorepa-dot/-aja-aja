package com.najanaja;

import java.util.List;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Comandos de prueba (requieren ser operador). */
@Mod.EventBusSubscriber(modid = NajaNajaMod.MOD_ID)
public class NajaCommands {

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("najanaja")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("spawn").executes(c -> spawn(c.getSource())))
                .then(Commands.literal("contaminar").executes(c -> affectNearby(c.getSource(), true)))
                .then(Commands.literal("restaurar").executes(c -> affectNearby(c.getSource(), false)))
                .then(Commands.literal("alza").executes(c -> hike(c.getSource(), true)))
                .then(Commands.literal("alza_off").executes(c -> hike(c.getSource(), false))));
    }

    private static int spawn(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = source.getLevel();
        Villager villager = EntityType.VILLAGER.create(level);
        if (villager == null) {
            return 0;
        }
        villager.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
        villager.getPersistentData().putBoolean(NajaLogic.K_ROLLED, true);
        villager.getPersistentData().putBoolean(NajaLogic.K_NAJA, true);
        villager.finalizeSpawn(level, level.getCurrentDifficultyAt(villager.blockPosition()),
                MobSpawnType.COMMAND, null, null);
        level.addFreshEntity(villager);
        source.sendSuccess(() -> Component.translatable("command.najanaja.spawned"), true);
        return 1;
    }

    private static int affectNearby(CommandSourceStack source, boolean infect) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = source.getLevel();
        long now = level.getDayTime();
        List<Villager> list = level.getEntitiesOfClass(Villager.class,
                player.getBoundingBox().inflate(NajaLogic.RADIUS), x -> !NajaLogic.isNaja(x));
        for (Villager villager : list) {
            if (infect) {
                NajaLogic.infect(villager, now);
            } else {
                NajaLogic.restore(villager);
            }
        }
        int count = list.size();
        source.sendSuccess(() -> Component.translatable(
                infect ? "command.najanaja.infected" : "command.najanaja.restored", count), true);
        return count;
    }

    private static int hike(CommandSourceStack source, boolean on) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        long end = on ? player.level().getDayTime() + NajaLogic.DAYS_3 : 0L;
        player.getPersistentData().putLong(NajaLogic.K_HIKE, end);
        source.sendSuccess(() -> Component.translatable(on ? "command.najanaja.hike_on" : "command.najanaja.hike_off"), true);
        return 1;
    }
}
