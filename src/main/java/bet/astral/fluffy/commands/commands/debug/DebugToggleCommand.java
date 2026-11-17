package bet.astral.fluffy.commands.commands.debug;

import bet.astral.cloudplusplus.annotations.Cloud;
import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.FluffyCommandRegisterer;
import bet.astral.fluffy.commands.FluffyCommand;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.incendo.cloud.description.Description;
import org.incendo.cloud.paper.PaperCommandManager;
import org.incendo.cloud.permission.Permission;

import java.io.File;
import java.io.IOException;

@Cloud
public class DebugToggleCommand extends FluffyCommand {
    public DebugToggleCommand(FluffyCommandRegisterer registerer, PaperCommandManager.Bootstrapped<CommandSender> commandManager) {
        super(registerer, commandManager);

        // /fluffy debug enable
        command(debug, "enable", Description.of("Enables debug mode"),
                b -> b.permission(Permission.of("fluffy.debug"))
                        .handler(ctx -> setDebug(ctx.sender(), true))
        ).register();

        // /fluffy debug disable
        command(debug, "disable", Description.of("Disables debug mode"),
                b -> b.permission(Permission.of("fluffy.debug"))
                        .handler(ctx -> setDebug(ctx.sender(), false))
        ).register();

        // /fluffy debug toggle
        command(debug, "toggle", Description.of("Toggles debug mode"),
                b -> b.permission(Permission.of("fluffy.debug"))
                        .handler(ctx -> toggleDebug(ctx.sender()))
        ).register();

        // Standalone shortcut command: /fdebug (aliases: /fluffy-debug, /fluffydebug)
        RegistrableCommand<? extends CommandSender> fdebug = command("fdebug", Description.of("Quick toggle for Fluffy debug mode"),
                b -> b.permission(Permission.anyOf(Permission.of("fluffy.debug"), Permission.of("fluffy.debug.toggle")))
                        .handler(ctx -> toggleDebug(ctx.sender())),
                "fluffy-debug", "fluffydebug"
        );
        fdebug.register();

        // /fdebug enable
        command(fdebug, "enable", Description.of("Enables debug mode"),
                b -> b.permission(Permission.of("fluffy.debug"))
                        .handler(ctx -> setDebug(ctx.sender(), true))
        ).register();

        // /fdebug disable
        command(fdebug, "disable", Description.of("Disables debug mode"),
                b -> b.permission(Permission.of("fluffy.debug"))
                        .handler(ctx -> setDebug(ctx.sender(), false))
        ).register();

        // /fdebug toggle
        command(fdebug, "toggle", Description.of("Toggles debug mode"),
                b -> b.permission(Permission.of("fluffy.debug"))
                        .handler(ctx -> toggleDebug(ctx.sender()))
        ).register();
    }

    private void setDebug(CommandSender sender, boolean enabled) {
        FluffyCombat.debug = enabled;
        saveDebugToConfig(enabled);
        sender.sendMessage(Component.text("[Fluffy] Debug mode " + (enabled ? "enabled." : "disabled."),
                enabled ? NamedTextColor.GREEN : NamedTextColor.RED));
    }

    private void toggleDebug(CommandSender sender) {
        FluffyCombat.debug = !FluffyCombat.debug;
        saveDebugToConfig(FluffyCombat.debug);
        sender.sendMessage(Component.text("[Fluffy] Debug mode toggled to: ", NamedTextColor.YELLOW)
                .append(Component.text(FluffyCombat.debug ? "ENABLED" : "DISABLED",
                        FluffyCombat.debug ? NamedTextColor.GREEN : NamedTextColor.RED))
                .append(Component.text(" (Click to toggle)", NamedTextColor.GRAY)
                        .hoverEvent(HoverEvent.showText(Component.text("Click to toggle debug mode", NamedTextColor.AQUA)))
                        .clickEvent(ClickEvent.runCommand("/fdebug toggle"))));
    }

    private void saveDebugToConfig(boolean enabled) {
        fluffy().getConfig().set("debug", enabled);
        try {
            fluffy().getConfig().save(new File(fluffy().getDataFolder(), "config.yml"));
        } catch (IOException e) {
            fluffy().getComponentLogger().warn("Failed to save debug setting to config.yml: {}", e.getMessage());
        }
    }
}
