package com.firstmcmod.smiteplugin;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Handles the /randomgive command.
 *
 * Usage: /randomgive
 *
 * Picks a random item from the Minecraft item registry and gives it to a
 * random online player. Can be used by any player or from the console.
 */
public class RandomGiveCommand {

    private static final Random RANDOM = new Random();

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
            CommandManager.literal("randomgive")
                .executes(ctx -> {
                    ServerCommandSource source = ctx.getSource();

                    // Need at least one online player to give to
                    List<ServerPlayerEntity> players =
                        new ArrayList<>(source.getServer().getPlayerManager().getPlayerList());
                    if (players.isEmpty()) {
                        source.sendError(Text.literal("No players are online!").formatted(Formatting.RED));
                        return 0;
                    }

                    // Pick a random online player
                    ServerPlayerEntity target = players.get(RANDOM.nextInt(players.size()));

                    // Collect all non-air items from the registry
                    List<Item> items = new ArrayList<>();
                    for (Item item : Registries.ITEM) {
                        if (item != Items.AIR) items.add(item);
                    }

                    // Pick a random item and give it — drops at feet if inventory is full
                    Item randomItem = items.get(RANDOM.nextInt(items.size()));
                    ItemStack stack = new ItemStack(randomItem);
                    target.giveItemStack(stack);

                    // Notify the lucky player
                    target.sendMessage(
                        Text.empty()
                            .append(Text.literal("🎲 Fate gave you: ").formatted(Formatting.GREEN))
                            .append(Text.translatable(randomItem.getTranslationKey()).formatted(Formatting.GOLD)),
                        false
                    );

                    // Notify the command sender (if different from the target)
                    source.sendFeedback(() ->
                        Text.empty()
                            .append(Text.literal("🎲 Gave ").formatted(Formatting.GREEN))
                            .append(Text.translatable(randomItem.getTranslationKey()).formatted(Formatting.GOLD))
                            .append(Text.literal(" to ").formatted(Formatting.GREEN))
                            .append(Text.literal(target.getName().getString()).formatted(Formatting.AQUA))
                            .append(Text.literal(".").formatted(Formatting.GREEN)),
                        true
                    );

                    SmitePlugin.LOGGER.info(
                        "{} gave random item {} to {}",
                        source.getName(),
                        Registries.ITEM.getId(randomItem),
                        target.getName().getString()
                    );

                    return 1;
                })
        );
    }
}
