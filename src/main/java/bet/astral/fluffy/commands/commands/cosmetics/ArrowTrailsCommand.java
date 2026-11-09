package bet.astral.fluffy.commands.commands.cosmetics;

import bet.astral.cloudplusplus.annotations.Cloud;
import bet.astral.fluffy.FluffyCommandRegisterer;
import bet.astral.fluffy.commands.FluffyCommand;
import bet.astral.fluffy.messenger.Translations;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.paper.PaperCommandManager;
import org.incendo.cloud.permission.Permission;

@Cloud
public class ArrowTrailsCommand extends FluffyCommand {
    public ArrowTrailsCommand(FluffyCommandRegisterer registerer, PaperCommandManager.Bootstrapped<CommandSender> commandManager) {
        super(registerer, commandManager);
        // Standalone command: /arrow-trails (aliases: /arrowtrails, /projectile-effects)
        command("arrow-trails", Translations.COMMAND_ARROW_TRAILS_DESCRIPTION,
                b -> b.permission(Permission.of("fluffy.arrow-trails"))
                        .senderType(Player.class)
                        .handler(this::handle), "arrowtrails", "projectile-effects").register();

        // Subcommand: /fluffy arrow-trails
        command(root, "arrow-trails", Translations.COMMAND_ARROW_TRAILS_DESCRIPTION,
                b -> b.permission(Permission.of("fluffy.arrow-trails"))
                        .senderType(Player.class)
                        .handler(this::handle)).register();
    }

    private void handle(@NonNull CommandContext<? extends Player> handler) {
        Player player = handler.sender();
        fluffy().getArrowTrailManager().getMenu().open(player);
    }
}
