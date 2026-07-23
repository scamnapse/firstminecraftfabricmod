package com.firstmcmod.smiteplugin;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.BanList;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.net.InetAddress;
import java.util.Date;

/**
 * Handles the /smite command for the Fabric port.
 *
 * Usage: /smite &lt;player&gt; [reason]
 *
 * Strikes the target player with a lightning bolt and bans them from the server.
 * Requires operator level 3 (equivalent to the original 'op' default permission).
 */
public class SmiteCommand {

    /**
     * Registers the /smite command with the Brigadier dispatcher.
     *
     * Command syntax:
     *   /smite &lt;player&gt;
     *   /smite &lt;player&gt; &lt;reason&gt;
     */
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
            CommandManager.literal("smite")
                .requires(source -> source.hasPermissionLevel(3))

                // /smite <player>
                .then(CommandManager.argument("target", EntityArgumentType.player())
                    .executes(ctx -> executeSmite(ctx, "Smitten by divine judgment."))

                    // /smite <player> <reason>
                    .then(CommandManager.argument("reason", StringArgumentType.greedyString())
                        .executes(ctx -> executeSmite(
                            ctx,
                            StringArgumentType.getString(ctx, "reason")
                        ))
                    )
                )
        );
    }

    private static int executeSmite(CommandContext<ServerCommandSource> ctx, String reason) {
        ServerCommandSource source = ctx.getSource();
        ServerPlayerEntity target;

        try {
            target = EntityArgumentType.getPlayer(ctx, "target");
        } catch (Exception e) {
            source.sendError(Text.literal("Player not found or not online.").formatted(Formatting.RED));
            return 0;
        }

        String targetName = target.getName().getString();
        String senderName = source.getName();

        // ── 1. Strike with lightning ──────────────────────────────────────────
        ServerWorld world = target.getServerWorld();
        world.spawnLightning(target.getPos(), false, null);

        // ── 2. Broadcast the smite to the whole server ────────────────────────
        source.getServer().getPlayerManager().broadcast(
            Text.empty()
                .append(Text.literal("⚡ ").formatted(Formatting.YELLOW))
                .append(Text.literal(targetName).formatted(Formatting.GOLD))
                .append(Text.literal(" has been smitten! ").formatted(Formatting.YELLOW))
                .append(Text.literal("[" + reason + "]").formatted(Formatting.GRAY)),
            false
        );

        // ── 3. Kick with a dramatic message before the ban takes effect ────────
        target.networkHandler.disconnect(
            Text.empty()
                .append(Text.literal("⚡ YOU HAVE BEEN SMITTEN ⚡\n\n").formatted(Formatting.YELLOW))
                .append(Text.literal("Reason: " + reason + "\n\n").formatted(Formatting.WHITE))
                .append(Text.literal("You have been permanently banned.").formatted(Formatting.RED))
        );

        // ── 4. Ban the player by profile ──────────────────────────────────────
        BanList<GameProfile> banList = source.getServer().getPlayerManager().getUserBanList();
        if (!banList.contains(target.getGameProfile())) {
            banList.add(new net.minecraft.server.BanEntry<>(
                target.getGameProfile(),
                null,        // created date (auto)
                senderName,  // banner
                null,        // expiry date (null = permanent)
                reason       // ban reason
            ));
        }

        // ── 5. Confirm to the command sender ──────────────────────────────────
        source.sendFeedback(() ->
            Text.empty()
                .append(Text.literal("⚡ Successfully smitten and banned ").formatted(Formatting.GREEN))
                .append(Text.literal(targetName).formatted(Formatting.GOLD))
                .append(Text.literal(".").formatted(Formatting.GREEN)),
            true
        );

        SmitePlugin.LOGGER.info("{} used /smite on {} | Reason: {}", senderName, targetName, reason);

        return 1;
    }
}
