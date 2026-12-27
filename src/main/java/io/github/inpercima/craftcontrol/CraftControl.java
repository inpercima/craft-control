package io.github.inpercima.craftcontrol;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.io.IOException;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CraftControl implements DedicatedServerModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("craft-control");
    private final ScriptRunner scripts = new ScriptRunner(
            FabricLoader.getInstance().getConfigDir().resolve("craft-control.properties"));

    @Override
    public void onInitializeServer() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("craftcontrol")
                        .requires(source -> source.permissions().hasPermission(
                                new Permission.HasCommandLevel(PermissionLevel.OWNERS)))
                        .then(Commands.literal("status").executes(context -> {
                            context.getSource().sendSuccess(() -> Component.literal(
                                    scripts.isRunning() ? "A script is running." : "No script is running."), false);
                            return 1;
                        }))
                        .then(Commands.literal("run")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(context -> run(context.getSource(),
                                                StringArgumentType.getString(context, "name")))))));
    }

    private int run(CommandSourceStack source, String name) {
        try {
            scripts.run(name, result -> {
                LOGGER.info(result);
                source.getServer().execute(() -> source.sendSuccess(() -> Component.literal(result), false));
            });
            source.sendSuccess(() -> Component.literal("Started script " + name + "."), false);
            return 1;
        } catch (IOException e) {
            LOGGER.error("Could not read Craft Control configuration", e);
            source.sendFailure(Component.literal("Could not read config/craft-control.properties. See server log."));
        } catch (IllegalArgumentException | IllegalStateException e) {
            source.sendFailure(Component.literal(e.getMessage()));
        }
        return 0;
    }
}
