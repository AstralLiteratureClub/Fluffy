package bet.astral.fluffy.commands;

import bet.astral.cloudplusplus.annotations.Cloud;
import bet.astral.fluffy.FluffyCommandRegisterer;
import bet.astral.fluffy.commands.arguments.LeaderboardTypeParser;
import bet.astral.fluffy.api.leaderboard.HologramLeaderboard;
import bet.astral.fluffy.api.leaderboard.LeaderboardType;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.messenger.v2.placeholder.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.description.Description;
import org.incendo.cloud.paper.PaperCommandManager;
import org.incendo.cloud.parser.standard.StringParser;
import org.incendo.cloud.permission.Permission;
import org.incendo.cloud.suggestion.SuggestionProvider;

import java.util.Locale;
import java.util.Map;

@Cloud
public class LeaderboardCommand extends FluffyCommand {
    public LeaderboardCommand(FluffyCommandRegisterer registerer, PaperCommandManager.Bootstrapped<CommandSender> commandManager) {
        super(registerer, commandManager);

        // 1. Root standalone command: /leaderboard (aliases: /lb, /top, /leaderboards)
        RegistrableCommand<? extends CommandSender> lbRoot = command("leaderboard", Translations.COMMAND_LEADERBOARD_DESCRIPTION,
                b -> b.permission(Permission.of("fluffy.leaderboard"))
                        .handler(this::handleHelp),
                "lb", "top", "leaderboards"
        );
        lbRoot.register();

        // /leaderboard <type>
        command(lbRoot, (String) null, Description.of("Views leaderboard for a statistic"),
                b -> b.permission(Permission.of("fluffy.leaderboard"))
                        .required(LeaderboardTypeParser.<CommandSender>leaderboardTypeComponent().name("type"))
                        .handler(this::handleView)
        ).register();

        // 2. /leaderboard admin ...
        RegistrableCommand<? extends CommandSender> adminRoot = command(lbRoot, "admin", Translations.COMMAND_LEADERBOARD_ADMIN_DESCRIPTION,
                b -> b.permission(Permission.of("fluffy.leaderboard.admin"))
                        .handler(this::handleAdminHelp)
        );
        adminRoot.register();

        registerAdminSubcommands(adminRoot);

        // 3. Under /fluffy leaderboard ...
        RegistrableCommand<? extends CommandSender> fluffyLb = command(root, "leaderboard", Translations.COMMAND_LEADERBOARD_DESCRIPTION,
                b -> b.permission(Permission.of("fluffy.leaderboard"))
                        .handler(this::handleHelp)
        );
        fluffyLb.register();

        // /fluffy leaderboard <type>
        command(fluffyLb, (String) null, Description.of("Views leaderboard for a statistic"),
                b -> b.permission(Permission.of("fluffy.leaderboard"))
                        .required(LeaderboardTypeParser.<CommandSender>leaderboardTypeComponent().name("type"))
                        .handler(this::handleView)
        ).register();

        RegistrableCommand<? extends CommandSender> fluffyAdmin = command(fluffyLb, "admin", Translations.COMMAND_LEADERBOARD_ADMIN_DESCRIPTION,
                b -> b.permission(Permission.of("fluffy.leaderboard.admin"))
                        .handler(this::handleAdminHelp)
        );
        fluffyAdmin.register();

        registerAdminSubcommands(fluffyAdmin);
    }

    private void registerAdminSubcommands(RegistrableCommand<? extends CommandSender> adminBase) {
        // admin set <name> <type>
        command(adminBase, "set", Description.of("Set a leaderboard hologram at your location"),
                b -> b.permission(Permission.of("fluffy.leaderboard.admin"))
                        .required(StringParser.<CommandSender>stringComponent().name("name"))
                        .required(LeaderboardTypeParser.<CommandSender>leaderboardTypeComponent().name("type"))
                        .handler(this::handleAdminSet)
        ).register();

        // admin remove <name>
        command(adminBase, "remove", Description.of("Remove a leaderboard hologram"),
                b -> b.permission(Permission.of("fluffy.leaderboard.admin"))
                        .required(StringParser.<CommandSender>stringComponent().name("name")
                                .suggestionProvider(SuggestionProvider.blockingStrings((ctx, input) -> fluffy().getLeaderboardManager().getHologramNames())))
                        .handler(this::handleAdminRemove)
        ).register();

        // admin list
        command(adminBase, "list", Description.of("List all registered leaderboard holograms"),
                b -> b.permission(Permission.of("fluffy.leaderboard.admin"))
                        .handler(this::handleAdminList)
        ).register();

        // admin update [name]
        command(adminBase, "update", Description.of("Update leaderboard hologram(s) immediately"),
                b -> b.permission(Permission.of("fluffy.leaderboard.admin"))
                        .optional(StringParser.<CommandSender>stringComponent().name("name")
                                .suggestionProvider(SuggestionProvider.blockingStrings((ctx, input) -> fluffy().getLeaderboardManager().getHologramNames())))
                        .handler(this::handleAdminUpdate)
        ).register();
    }

    private void handleHelp(@NonNull CommandContext<? extends CommandSender> context) {
        CommandSender sender = context.sender();
        messenger.message(sender, Translations.LEADERBOARD_HELP,
                Placeholder.of("types", String.join(", ", LeaderboardType.getSuggestions()))
        );
    }

    private void handleAdminHelp(@NonNull CommandContext<? extends CommandSender> context) {
        CommandSender sender = context.sender();
        messenger.message(sender, Translations.LEADERBOARD_ADMIN_HELP);
    }

    private void handleView(@NonNull CommandContext<? extends CommandSender> context) {
        CommandSender sender = context.sender();
        LeaderboardType type = context.get("type");
        fluffy().getLeaderboardManager().renderLeaderboard(type, false).thenAccept(sender::sendMessage);
    }

    private void handleAdminSet(@NonNull CommandContext<? extends CommandSender> context) {
        CommandSender sender = context.sender();
        if (!(sender instanceof Player player)) {
            messenger.message(sender, Translations.LEADERBOARD_ADMIN_PLAYER_ONLY);
            return;
        }

        String name = context.get("name");
        LeaderboardType type = context.get("type");

        fluffy().getLeaderboardManager().createOrUpdateHologram(name, type, player.getLocation());
        messenger.message(sender, Translations.LEADERBOARD_ADMIN_SET_SUCCESS,
                Placeholder.of("name", name),
                Placeholder.of("type", resolveTypeName(type))
        );
    }

    private void handleAdminRemove(@NonNull CommandContext<? extends CommandSender> context) {
        CommandSender sender = context.sender();
        String name = context.get("name");
        boolean removed = fluffy().getLeaderboardManager().removeHologram(name);
        if (removed) {
            messenger.message(sender, Translations.LEADERBOARD_ADMIN_REMOVE_SUCCESS,
                    Placeholder.of("name", name)
            );
        } else {
            messenger.message(sender, Translations.LEADERBOARD_ADMIN_REMOVE_NOT_FOUND,
                    Placeholder.of("name", name)
            );
        }
    }

    private void handleAdminList(@NonNull CommandContext<? extends CommandSender> context) {
        CommandSender sender = context.sender();
        Map<String, HologramLeaderboard> holograms = fluffy().getLeaderboardManager().getHolograms();
        if (holograms.isEmpty()) {
            messenger.message(sender, Translations.LEADERBOARD_ADMIN_LIST_EMPTY);
            return;
        }

        messenger.message(sender, Translations.LEADERBOARD_ADMIN_LIST_HEADER,
                Placeholder.of("count", String.valueOf(holograms.size()))
        );

        for (HologramLeaderboard hl : holograms.values()) {
            messenger.message(sender, Translations.LEADERBOARD_ADMIN_LIST_ENTRY,
                    Placeholder.of("name", hl.getName()),
                    Placeholder.of("type", resolveTypeName(hl.getType())),
                    Placeholder.of("world", hl.getWorldName()),
                    Placeholder.of("x", String.format(Locale.ROOT, "%.1f", hl.getX())),
                    Placeholder.of("y", String.format(Locale.ROOT, "%.1f", hl.getY())),
                    Placeholder.of("z", String.format(Locale.ROOT, "%.1f", hl.getZ()))
            );
        }
    }

    private net.kyori.adventure.text.Component resolveTypeName(@org.jetbrains.annotations.Nullable LeaderboardType type) {
        bet.astral.messenger.v2.translation.TranslationKey key = type != null ? type.getDisplayNameKey() : Translations.LEADERBOARD_TYPE_UNKNOWN;
        net.kyori.adventure.text.Component parsed;
        synchronized (messenger) {
            parsed = messenger.disablePrefixForNextParse().parseComponent(key, Locale.US, bet.astral.messenger.v2.component.ComponentType.CHAT);
        }
        return parsed != null ? parsed : net.kyori.adventure.text.Component.text(type != null ? type.getId() : key.getKey());
    }

    private void handleAdminUpdate(@NonNull CommandContext<? extends CommandSender> context) {
        CommandSender sender = context.sender();
        String name = context.<String>optional("name").orElse(null);
        if (name != null) {
            HologramLeaderboard hl = fluffy().getLeaderboardManager().getHologram(name);
            if (hl == null) {
                messenger.message(sender, Translations.LEADERBOARD_ADMIN_REMOVE_NOT_FOUND,
                        Placeholder.of("name", name)
                );
                return;
            }
            fluffy().getLeaderboardManager().updateHologram(hl);
            messenger.message(sender, Translations.LEADERBOARD_ADMIN_UPDATE_SUCCESS,
                    Placeholder.of("name", name)
            );
        } else {
            fluffy().getLeaderboardManager().updateAllHolograms();
            messenger.message(sender, Translations.LEADERBOARD_ADMIN_UPDATE_ALL,
                    Placeholder.of("count", String.valueOf(fluffy().getLeaderboardManager().getHolograms().size()))
            );
        }
    }
}
