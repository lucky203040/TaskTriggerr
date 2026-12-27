package com.luckyrng.tasktrigger;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public class TaskTriggerMod implements ModInitializer {
    private enum TriggerType { FAIL, SUCCEED }
    private record TriggerKey(ResourceLocation dimension, BlockPos pos) {}
    private static final Map<TriggerKey, TriggerType> TRIGGERS = new HashMap<>();
    private static final Map<UUID, Integer> FAIL_COUNTDOWNS = new HashMap<>();

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(literal("task").requires(source -> source.hasPermission(2))
                .then(literal("fail").then(argument("player", EntityArgument.player())
                    .executes(ctx -> { startFail(ctx.getSource().getServer(), EntityArgument.getPlayer(ctx, "player")); return 1; })))
                .then(literal("succeed").then(argument("player", EntityArgument.player())
                    .executes(ctx -> { succeed(ctx.getSource().getServer(), EntityArgument.getPlayer(ctx, "player")); return 1; })))
                .then(literal("trigger")
                    .then(literal("fail").then(argument("x", IntegerArgumentType.integer())
                        .then(argument("y", IntegerArgumentType.integer()).then(argument("z", IntegerArgumentType.integer())
                            .executes(ctx -> registerTrigger(ctx.getSource().getLevel(), new BlockPos(
                                IntegerArgumentType.getInteger(ctx, "x"), IntegerArgumentType.getInteger(ctx, "y"), IntegerArgumentType.getInteger(ctx, "z")), TriggerType.FAIL, ctx.getSource().getServer()))))))
                    .then(literal("succeed").then(argument("x", IntegerArgumentType.integer())
                        .then(argument("y", IntegerArgumentType.integer()).then(argument("z", IntegerArgumentType.integer())
                            .executes(ctx -> registerTrigger(ctx.getSource().getLevel(), new BlockPos(
                                IntegerArgumentType.getInteger(ctx, "x"), IntegerArgumentType.getInteger(ctx, "y"), IntegerArgumentType.getInteger(ctx, "z")), TriggerType.SUCCEED, ctx.getSource().getServer()))))))
                    .then(literal("remove").then(argument("x", IntegerArgumentType.integer())
                        .then(argument("y", IntegerArgumentType.integer()).then(argument("z", IntegerArgumentType.integer())
                            .executes(ctx -> removeTrigger(ctx.getSource().getLevel(), new BlockPos(
                                IntegerArgumentType.getInteger(ctx, "x"), IntegerArgumentType.getInteger(ctx, "y"), IntegerArgumentType.getInteger(ctx, "z")), ctx.getSource().getServer()))))))
            )
        );

        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;
            TriggerType type = TRIGGERS.get(new TriggerKey(serverLevel.dimension().location(), hit.getBlockPos().immutable()));
            if (type == null) return InteractionResult.PASS;
            if (type == TriggerType.FAIL) startFail(serverLevel.getServer(), serverPlayer);
            else succeed(serverLevel.getServer(), serverPlayer);
            return InteractionResult.SUCCESS;
        });

        ServerTickEvents.END_SERVER_TICK.register(TaskTriggerMod::tickCountdowns);
    }

    private static int registerTrigger(ServerLevel level, BlockPos pos, TriggerType type, MinecraftServer server) {
        TRIGGERS.put(new TriggerKey(level.dimension().location(), pos.immutable()), type);
        return 1;
    }

    private static int removeTrigger(ServerLevel level, BlockPos pos, MinecraftServer server) {
        TRIGGERS.remove(new TriggerKey(level.dimension().location(), pos.immutable()));
        return 1;
    }

    private static void startFail(MinecraftServer server, ServerPlayer player) {
        FAIL_COUNTDOWNS.put(player.getUUID(), 60);
        player.displayClientMessage(Component.literal("§c§l3..."), true);
        play(player.serverLevel(), player.blockPosition(), "minecraft:entity.warden.roar", 0.9f, 0.75f);
    }

    private static void succeed(MinecraftServer server, ServerPlayer player) {
        player.displayClientMessage(Component.literal("§a§lTASK COMPLETE!"), true);
        ServerLevel level = player.serverLevel();
        play(level, player.blockPosition(), "minecraft:ui.toast.challenge_complete", 1.0f, 1.0f);
        for (int i = 0; i < 5; i++) {
            double x = player.getX() + (i - 2) * 0.45;
            double y = player.getY() + 8.0 + (i % 2) * 0.6;
            double z = player.getZ() + ((i % 2 == 0) ? 0.35 : -0.35);
            ItemEntity diamond = new ItemEntity(level, x, y, z, new ItemStack(Items.DIAMOND));
            diamond.setDeltaMovement(0.0, -0.05, 0.0);
            level.addFreshEntity(diamond);
        }
        play(level, player.blockPosition(), "minecraft:entity.player.levelup", 0.9f, 1.25f);
    }

    private static void tickCountdowns(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Integer>> iterator = FAIL_COUNTDOWNS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) { iterator.remove(); continue; }
            int ticks = entry.getValue() - 1;
            if (ticks == 40 || ticks == 20) {
                int seconds = ticks / 20;
                player.displayClientMessage(Component.literal("§c§l" + seconds + "..."), true);
                play(player.serverLevel(), player.blockPosition(), "minecraft:block.note_block.pling", 0.8f, seconds == 2 ? 0.8f : 0.65f);
            }
            if (ticks <= 0) {
                player.displayClientMessage(Component.literal("§4§lFAILED"), true);
                player.kill(player.serverLevel());
                iterator.remove();
            } else entry.setValue(ticks);
        }
    }

    private static void play(ServerLevel level, BlockPos pos, String id, float volume, float pitch) {
        var sound = BuiltInRegistries.SOUND_EVENT.getValue(ResourceLocation.parse(id));
        if (sound != null) level.playSound(null, pos, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
