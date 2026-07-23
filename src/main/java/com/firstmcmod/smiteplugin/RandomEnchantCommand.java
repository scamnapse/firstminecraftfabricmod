package com.firstmcmod.smiteplugin;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;
import java.util.Random;

/**
 * Handles the /randomenchant command.
 *
 * Usage: /randomenchant
 *
 * Picks a random enchantment at a random level from 1 to 100 and applies it
 * to whatever item the player is currently holding in their main hand.
 * Works on any item regardless of normal enchantability restrictions.
 * Requires operator level 2.
 */
public class RandomEnchantCommand {

    private static final Random RANDOM = new Random();

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
            CommandManager.literal("randomenchant")
                .requires(source -> source.isExecutedByPlayer() && source.hasPermissionLevel(2))
                .executes(ctx -> {
                    ServerCommandSource source = ctx.getSource();
                    ServerPlayerEntity player = source.getPlayerOrThrow();

                    ItemStack stack = player.getMainHandStack();
                    if (stack.isEmpty()) {
                        player.sendMessage(
                            Text.literal("✨ Hold an item in your main hand first!").formatted(Formatting.RED),
                            false
                        );
                        return 0;
                    }

                    // Fetch enchantments from the dynamic (data-driven) registry
                    var enchantmentRegistry = source.getServer()
                        .getRegistryManager()
                        .getOrThrow(RegistryKeys.ENCHANTMENT);

                    List<RegistryEntry.Reference<Enchantment>> enchantments =
                        enchantmentRegistry.streamEntries().toList();

                    if (enchantments.isEmpty()) {
                        player.sendMessage(
                            Text.literal("No enchantments found in registry!").formatted(Formatting.RED),
                            false
                        );
                        return 0;
                    }

                    // Pick a random enchantment and a random level 1–100
                    RegistryEntry<Enchantment> randomEnchant =
                        enchantments.get(RANDOM.nextInt(enchantments.size()));
                    int level = RANDOM.nextInt(100) + 1;

                    // Apply via the item's enchantments component so it works on any item,
                    // bypassing normal enchantability checks entirely.
                    ItemEnchantmentsComponent existing = stack.getOrDefault(
                        DataComponentTypes.ENCHANTMENTS, ItemEnchantmentsComponent.DEFAULT
                    );
                    ItemEnchantmentsComponent.Builder builder =
                        new ItemEnchantmentsComponent.Builder(existing);
                    builder.set(randomEnchant, level);
                    stack.set(DataComponentTypes.ENCHANTMENTS, builder.build());

                    // Build a display-friendly enchantment name
                    String enchantPath = randomEnchant.getKey()
                        .map(k -> k.getValue().getPath())
                        .orElse("unknown");

                    player.sendMessage(
                        Text.empty()
                            .append(Text.literal("✨ Applied: ").formatted(Formatting.LIGHT_PURPLE))
                            .append(Text.translatable(randomEnchant.value().getTranslationKey())
                                .formatted(Formatting.GOLD))
                            .append(Text.literal(" " + toRoman(level)).formatted(Formatting.YELLOW))
                            .append(Text.literal(" to your ").formatted(Formatting.LIGHT_PURPLE))
                            .append(Text.translatable(stack.getItem().getTranslationKey())
                                .formatted(Formatting.AQUA))
                            .append(Text.literal("!").formatted(Formatting.LIGHT_PURPLE)),
                        false
                    );

                    SmitePlugin.LOGGER.info(
                        "{} applied enchant {} level {} to {}",
                        player.getName().getString(),
                        enchantPath,
                        level,
                        stack.getItem().getTranslationKey()
                    );

                    return 1;
                })
        );
    }

    /**
     * Converts integers 1–20 to Roman numerals for a classic MC enchant feel.
     * Falls back to plain Arabic numerals for anything above 20.
     */
    private static String toRoman(int n) {
        if (n < 1 || n > 20) return String.valueOf(n);
        String[] numerals = {
            "", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X",
            "XI", "XII", "XIII", "XIV", "XV", "XVI", "XVII", "XVIII", "XIX", "XX"
        };
        return numerals[n];
    }
}
