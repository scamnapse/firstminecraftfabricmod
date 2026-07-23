package com.firstmcmod.smiteplugin;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric mod entry point for SmitePlugin.
 *
 * Registers the /smite command via Fabric's CommandRegistrationCallback,
 * which in turn uses Minecraft's Brigadier command framework.
 */
public class SmitePlugin implements ModInitializer {

    public static final String MOD_ID = "smiteplugin";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("SmitePlugin enabled! Divine justice is ready.");

        // Register all commands using Fabric API's command callback
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            SmiteCommand.register(dispatcher);
            RandomGiveCommand.register(dispatcher);
            RandomSummonCommand.register(dispatcher);
            RandomEnchantCommand.register(dispatcher);
        });
    }
}
