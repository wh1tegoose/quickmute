package com.example.quickmute;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class QuickMuteClient implements ClientModInitializer {
    public static MuteConfig CONFIG;

    @Override
    public void onInitializeClient() {
        CONFIG = MuteConfig.load();

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(buildCommand("goosemute", "mute"));
            dispatcher.register(buildCommand("gooseban", "ban"));
            dispatcher.register(ClientCommands.literal("rules")
                    .executes(ctx -> {
                        Minecraft client = ctx.getSource().getClient();
                        client.execute(() -> client.setScreen(new RulesManagerScreen(CONFIG)));
                        return 1;
                    }));
        });

    }

    private LiteralArgumentBuilder<FabricClientCommandSource> buildCommand(String literal, String mode) {
        return ClientCommands.literal(literal)
                .then(ClientCommands.literal("reload")
                        .executes(ctx -> {
                            CONFIG = MuteConfig.load();
                            ctx.getSource().sendFeedback(Component.literal("§a[QuickMute] Конфиг правил перезагружен!"));
                            return 1;
                        }))
                .then(ClientCommands.argument("player", StringArgumentType.word())
                        .executes(ctx -> {
                            String player = StringArgumentType.getString(ctx, "player");
                            Minecraft client = ctx.getSource().getClient();
                            client.execute(() -> client.setScreen(new MuteScreen(player, CONFIG, mode)));
                            return 1;
                        }));
    }
}
