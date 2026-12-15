package com.najanaja;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NajaNajaMod.MOD_ID)
public class NajaEvents {

    // Cada aldeano "nace" ñaja ñaja (o no) una sola vez, al aparecer por primera vez.
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Villager villager) {
            NajaLogic.rollBirth(villager);
        }
    }

    // Una vez por segundo: convivencia, contaminacion y restauracion.
    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Villager villager
                && !villager.level().isClientSide()
                && villager.tickCount % 20 == 0) {
            NajaLogic.tick(villager);
        }
    }

    // Muere un ñaja ñaja: alza de precios de 3 dias.
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Villager villager) || !NajaLogic.isNaja(villager)) {
            return;
        }
        if (!(villager.level() instanceof ServerLevel level)) {
            return;
        }
        long end = level.getDayTime() + NajaLogic.DAYS_3;
        Entity killer = event.getSource().getEntity();
        if (killer instanceof ServerPlayer player) {
            NajaLogic.startHike(player, end);
        } else {
            for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                NajaLogic.startHike(player, end);
            }
        }
    }

    // Al abrir el menu de comercio: si hay alza activa, los precios suben.
    @SubscribeEvent
    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getContainer() instanceof MerchantMenu menu)) {
            return;
        }
        if (player.getPersistentData().getLong(NajaLogic.K_HIKE) <= player.level().getDayTime()) {
            return;
        }
        for (MerchantOffer offer : menu.getOffers()) {
            offer.addToSpecialPriceDiff(offer.getBaseCostA().getCount() * NajaLogic.HIKE_EXTRA_FACTOR);
        }
        player.displayClientMessage(Component.translatable("message.najanaja.hike_active"), true);
    }

    // El alza se conserva al morir.
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        long until = event.getOriginal().getPersistentData().getLong(NajaLogic.K_HIKE);
        if (until > 0L) {
            event.getEntity().getPersistentData().putLong(NajaLogic.K_HIKE, until);
        }
    }

    // Clic derecho con un catalejo sobre un aldeano: dice si es ñaja ñaja / esta contaminado.
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Villager villager) || !event.getItemStack().is(Items.SPYGLASS)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getLevel().isClientSide()) {
            return;
        }
        String key;
        if (NajaLogic.isNaja(villager)) {
            key = "message.najanaja.is_naja";
        } else if (NajaLogic.isInfected(villager)) {
            key = "message.najanaja.infected";
        } else {
            key = "message.najanaja.normal";
        }
        event.getEntity().displayClientMessage(Component.translatable(key), true);
    }
}
