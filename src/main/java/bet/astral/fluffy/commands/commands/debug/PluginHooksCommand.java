package bet.astral.fluffy.commands.commands.debug;

import bet.astral.cloudplusplus.annotations.Cloud;
import bet.astral.fluffy.FluffyCommandRegisterer;
import bet.astral.fluffy.commands.FluffyCommand;
import bet.astral.fluffy.hooks.Hook;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.placeholder.Placeholder;
import org.bukkit.command.CommandSender;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.paper.PaperCommandManager;
import org.incendo.cloud.permission.Permission;

@Cloud
public class PluginHooksCommand extends FluffyCommand {
    public PluginHooksCommand(FluffyCommandRegisterer registerer, PaperCommandManager.Bootstrapped<CommandSender> commandManager) {
        super(registerer, commandManager);
        command(debug, "plugin-hooks", Translations.COMMAND_PLUGIN_HOOKS_DESCRIPTION,
                b -> b.permission(Permission.of("fluffy.debug.plugin-hooks"))
                        .handler(this::handle)).register();
    }

    private void handle(@NonNull CommandContext<? extends CommandSender> handler){
        CommandSender sender = handler.sender();
        for (Hook hook : fluffy().getHookManager().getHooks()){
            fluffy().getMessenger().message(sender, Translations.COMMAND_PLUGIN_HOOKS_INFO,
                    Placeholder.of("name", hook.getClass().getSimpleName()),
                    Placeholder.of("state", hook.state().name())
            );
        }
    }
}
