package bet.astral.fluffy.commands.admin;

import bet.astral.cloudplusplus.annotations.Cloud;
import bet.astral.fluffy.FluffyCommandRegisterer;
import bet.astral.fluffy.api.events.migration.FluffyOtherPluginMigrationEvent;
import bet.astral.fluffy.commands.FluffyCommand;
import bet.astral.fluffy.messenger.Translations;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.paper.PaperCommandManager;
import org.incendo.cloud.permission.Permission;

import java.util.concurrent.TimeUnit;

import static bet.astral.fluffy.FluffyCombat.emergencyStop;

@Cloud
public class MigrationCommand extends FluffyCommand {
    public MigrationCommand(FluffyCommandRegisterer registerer, PaperCommandManager.Bootstrapped<CommandSender> commandManager) {
        super(registerer, commandManager);
        RegistrableCommand<? extends CommandSender> migrationRoot = command(root, "migration", Translations.COMMAND_BLOCK_OWNER_DESCRIPTION,
                b -> b.permission(Permission.of("fluffy.emergency-stop"))
                        .senderType(ConsoleCommandSender.class)
                        .handler(this::handle));

        migrationRoot.register();
    }

    private void handle(@NonNull CommandContext<ConsoleCommandSender> handler){
        if (fluffy().getStatisticManager().isMigrationEnabled()) {
            return;
        }

        fluffy().getStatisticManager().setMigrationEnabled(true);
        Bukkit.broadcast(Component.text(""), "fluffy.admin.migration");
        Bukkit.broadcast(Component.text("FLUFFY IMPORT MIGRATION IS ENABLED!", NamedTextColor.RED));
        Bukkit.broadcast(Component.text("FLUFFY IMPORT MIGRATION IS ENABLED!", NamedTextColor.RED));
        Bukkit.broadcast(Component.text("FLUFFY IMPORT MIGRATION IS ENABLED!", NamedTextColor.RED));

        Bukkit.broadcast(Component.text(""));
        emergencyStop = true;
        Bukkit.broadcast(Component.text("FLUFFY | All players will be removed from the server to migrate other plugin's statistics to the server."));
        Bukkit.broadcast(Component.text("FLUFFY | All players will be removed from the server to migrate other plugin's statistics to the server."));
        Bukkit.broadcast(Component.text("FLUFFY | All players will be removed from the server to migrate other plugin's statistics to the server."));

        Bukkit.broadcast(Component.text(""));
        Bukkit.getOnlinePlayers().forEach(p->p.kick(Component.text("FLUFFY MIGRATION IS ENABLED. CHECK CONSOLE FOR INFORMATION!")));

        FluffyOtherPluginMigrationEvent fluffyOtherPluginMigrationEvent = new FluffyOtherPluginMigrationEvent(fluffy());
        fluffyOtherPluginMigrationEvent.callEvent();

        Bukkit.broadcast(Component.text("FLUFFY | Event has fired waiting 30 seconds to restart the server."));
        Bukkit.broadcast(Component.text("FLUFFY | Event has fired waiting 30 seconds to restart the server."));
        Bukkit.broadcast(Component.text("FLUFFY | Event has fired waiting 30 seconds to restart the server."));
        fluffy().getServer().getAsyncScheduler().runDelayed(fluffy(), task->fluffy().getServer().restart(), 30, TimeUnit.SECONDS);
    }
}
