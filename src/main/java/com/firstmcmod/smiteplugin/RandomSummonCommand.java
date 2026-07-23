package com.firstmcmod.smiteplugin;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.registry.Registries;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Handles the /randomsummon command.
 *
 * Usage: /randomsummon
 *
 * Picks a random entity type from the Minecraft entity registry and spawns it
 * within a random radius (1–16 blocks) of a randomly chosen online player.
 * Requires operator level 2.
 */
public class RandomSummonCommand {

    private static final Random RANDOM = new Random();
    /** Max horizontal offset in blocks from the target player. */
    private static final double SPAWN_RADIUS = 16.0;

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
            CommandManager.literal("randomsummon")
                // Op level 2 — spawning random mobs (potentially bosses) is disruptive
                .requires(source -> source.hasPermissionLevel(2))
                .executes(ctx -> {
                    ServerCommandSource source = ctx.getSource();

                    // Need at least one online player to spawn near
                    List<ServerPlayerEntity> players =
                        new ArrayList<>(source.getServer().getPlayerManager().getPlayerList());
                    if (players.isEmpty()) {
                        source.sendError(Text.literal("No players are online!").formatted(Formatting.RED));
                        return 0;
                    }

                    // Pick a random online player to spawn near
                    ServerPlayerEntity targetPlayer = players.get(RANDOM.nextInt(players.size()));
                    ServerWorld world = targetPlayer.getServerWorld();

                    // Collect all entity types except the player entity itself
                    List<EntityType<?>> entityTypes = new ArrayList<>();
                    for (EntityType<?> type : Registries.ENTITY_TYPE) {
                        if (type != EntityType.PLAYER) entityTypes.add(type);
                    }

                    // Pick a random entity type; retry up to 10 times for uncreatable types
                    Entity entity = null;
                    EntityType<?> chosenType = null;
                    for (int attempt = 0; attempt < 10; attempt++) {
                        chosenType = entityTypes.get(RANDOM.nextInt(entityTypes.size()));
                        entity = chosenType.create(world, SpawnReason.COMMAND);
                        if (entity != null) break;
                    }

                    if (entity == null || chosenType == null) {
                        source.sendError(
                            Text.literal("🎲 Failed to summon an entity — try again!").formatted(Formatting.RED)
                        );
                        return 0;
                    }

                    // Random offset within SPAWN_RADIUS blocks on the horizontal plane
                    double angle  = RANDOM.nextDouble() * 2 * Math.PI;
                    double dist   = RANDOM.nextDouble() * SPAWN_RADIUS;
                    double spawnX = targetPlayer.getX() + Math.cos(angle) * dist;
                    double spawnZ = targetPlayer.getZ() + Math.sin(angle) * dist;
                    double spawnY = targetPlayer.getY(); // keep same Y level for safety

                    entity.refreshPositionAndAngles(spawnX, spawnY, spawnZ, RANDOM.nextFloat() * 360, 0);
                    world.spawnEntity(entity);

                    String entityKey = Registries.ENTITY_TYPE.getId(chosenType).toString();

                    // Notify the target player
                    targetPlayer.sendMessage(
                        Text.empty()
                            .append(Text.literal("⚠ A ").formatted(Formatting.YELLOW))
                            .append(Text.translatable(chosenType.getTranslationKey()).formatted(Formatting.GOLD))
                            .append(Text.literal(" just appeared nearby!").formatted(Formatting.YELLOW)),
                        false
                    );

                    // Confirm to command sender
                    final EntityType<?> finalType = chosenType;
                    source.sendFeedback(() ->
                        Text.empty()
                            .append(Text.literal("🎲 Summoned ").formatted(Formatting.GREEN))
                            .append(Text.translatable(finalType.getTranslationKey()).formatted(Formatting.GOLD))
                            .append(Text.literal(" near ").formatted(Formatting.GREEN))
                            .append(Text.literal(targetPlayer.getName().getString()).formatted(Formatting.AQUA))
                            .append(Text.literal(String.format(" (%.1f blocks away)", dist)).formatted(Formatting.GRAY)),
                        true
                    );

                    SmitePlugin.LOGGER.info(
                        "{} summoned {} near {} at distance {:.1f}",
                        source.getName(), entityKey, targetPlayer.getName().getString(), dist
                    );

                    return 1;
                })
        );
    }
}
