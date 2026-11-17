package bet.astral.fluffy.commands.commands;

import bet.astral.cloudplusplus.annotations.Cloud;
import bet.astral.fluffy.FluffyCommandRegisterer;
import bet.astral.fluffy.commands.FluffyCommand;
import bet.astral.fluffy.leaderboard.HologramLeaderboard;
import bet.astral.fluffy.leaderboard.LeaderboardType;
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

        // 1. Root /leaderboard [type] (aliases /lb, /top, /leaderboards)
        command("leaderboard", Translations.COMMAND_LEADERBOARD_DESCRIPTION,
                b -> b.permission(Permission.of("fluffy.leaderboard"))
                        .optional(StringParser.<CommandSender>stringComponent().name("type")
                                .suggestionProvider(SuggestionProvider.blockingStrings((ctx, input) -> LeaderboardType.getSuggestions())))
                        .handler(this::handleView),
                "lb", "top", "leaderboards"
        ).register();

        // 2. /leaderboard admin ...
        command("leaderboard", Description.of("Set a leaderboard hologram"),
                b -> b.literal("admin")
                        .literal("set")
                        .permission(Permission.of("fluffy.leaderboard.admin"))
                        .required(StringParser.<CommandSender>stringComponent().name("name"))
                        .required(StringParser.<CommandSender>stringComponent().name("type")
                                .suggestionProvider(SuggestionProvider.blockingStrings((ctx, input) -> LeaderboardType.getSuggestions())))
                        .handler(this::handleAdminSet),
                "lb", "top", "leaderboards"
        ).register();

        command("leaderboard", Description.of("Remove a leaderboard hologram"),
                b -> b.literal("admin")
                        .literal("remove")
                        .permission(Permission.of("fluffy.leaderboard.admin"))
                        .required(StringParser.<CommandSender>stringComponent().name("name")
                                .suggestionProvider(SuggestionProvider.blockingStrings((ctx, input) -> fluffy().getLeaderboardManager().getHologramNames())))
                        .handler(this::handleAdminRemove),
                "lb", "top", "leaderboards"
        ).register();

        command("leaderboard", Description.of("List all leaderboard holograms"),
                b -> b.literal("admin")
                        .literal("list")
                        .permission(Permission.of("fluffy.leaderboard.admin"))
                        .handler(this::handleAdminList),
                "lb", "top", "leaderboards"
        ).register();

        command("leaderboard", Description.of("Update leaderboard hologram(s)"),
                b -> b.literal("admin")
                        .literal("update")
                        .permission(Permission.of("fluffy.leaderboard.admin"))
                        .optional(StringParser.<CommandSender>stringComponent().name("name")
                                .suggestionProvider(SuggestionProvider.blockingStrings((ctx, input) -> fluffy().getLeaderboardManager().getHologramNames())))
                        .handler(this::handleAdminUpdate),
                "lb", "top", "leaderboards"
        ).register();

        // 3. /fluffy leaderboard [type]
        command(root, "leaderboard", Translations.COMMAND_LEADERBOARD_DESCRIPTION,
                b -> b.permission(Permission.of("fluffy.leaderboard"))
                        .optional(StringParser.<CommandSender>stringComponent().name("type")
                                .suggestionProvider(SuggestionProvider.blockingStrings((ctx, input) -> LeaderboardType.getSuggestions())))
                        .handler(this::handleView)
        ).register();

        command(root, "leaderboard", Description.of("Leaderboard admin commands"),
                b -> b.literal("admin")
                        .literal("set")
                        .permission(Permission.of("fluffy.leaderboard.admin"))
                        .required(StringParser.<CommandSender>stringComponent().name("name"))
                        .required(StringParser.<CommandSender>stringComponent().name("type")
                                .suggestionProvider(SuggestionProvider.blockingStrings((ctx, input) -> LeaderboardType.getSuggestions())))
                        .handler(this::handleAdminSet)
        ).register();

        command(root, "leaderboard", Description.of("Leaderboard admin commands"),
                b -> b.literal("admin")
                        .literal("remove")
                        .permission(Permission.of("fluffy.leaderboard.admin"))
                        .required(StringParser.<CommandSender>stringComponent().name("name")
                                .suggestionProvider(SuggestionProvider.blockingStrings((ctx, input) -> fluffy().getLeaderboardManager().getHologramNames())))
                        .handler(this::handleAdminRemove)
        ).register();

        command(root, "leaderboard", Description.of("Leaderboard admin commands"),
                b -> b.literal("admin")
                        .literal("list")
                        .permission(Permission.of("fluffy.leaderboard.admin"))
                        .handler(this::handleAdminList)
        ).register();

        command(root, "leaderboard", Description.of("Leaderboard admin commands"),
                b -> b.literal("admin")
                        .literal("update")
                        .permission(Permission.of("fluffy.leaderboard.admin"))
                        .optional(StringParser.<CommandSender>stringComponent().name("name")
                                .suggestionProvider(SuggestionProvider.blockingStrings((ctx, input) -> fluffy().getLeaderboardManager().getHologramNames())))
                        .handler(this::handleAdminUpdate)
        ).register();
    }

    private void handleView(@NonNull CommandContext<? extends CommandSender> context) {
        CommandSender sender = context.sender();
        String typeStr = context.<String>optional("type").orElse(null);
        if (typeStr == null) {
            sender.sendMessage(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                    .deserialize("<yellow>Usage: <white>/leaderboard <" + String.join("|", LeaderboardType.getSuggestions()) + ">"));
            return;
        }

        LeaderboardType type = LeaderboardType.parse(typeStr);
        if (type == null) {
            messenger.message(sender, Translations.LEADERBOARD_UNKNOWN_TYPE,
                    Placeholder.of("type", typeStr),
                    Placeholder.of("types", String.join(", ", LeaderboardType.getSuggestions()))
            );
            return;
        }

        fluffy().getLeaderboardManager().renderLeaderboard(type, false).thenAccept(sender::sendMessage);
    }

    private void handleAdminSet(@NonNull CommandContext<? extends CommandSender> context) {
        CommandSender sender = context.sender();
        if (!(sender instanceof Player player)) {
            messenger.message(sender, Translations.LEADERBOARD_ADMIN_PLAYER_ONLY);
            return;
        }

        String name = context.get("name");
        String typeStr = context.get("type");
        LeaderboardType type = LeaderboardType.parse(typeStr);
        if (type == null) {
            messenger.message(sender, Translations.LEADERBOARD_UNKNOWN_TYPE,
                    Placeholder.of("type", typeStr),
                    Placeholder.of("types", String.join(", ", LeaderboardType.getSuggestions()))
            );
            return;
        }

        fluffy().getLeaderboardManager().createOrUpdateHologram(name, type, player.getLocation());
        messenger.message(sender, Translations.LEADERBOARD_ADMIN_SET_SUCCESS,
                Placeholder.of("name", name),
                Placeholder.of("type", type.getDisplayName())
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
                    Placeholder.of("type", hl.getType() != null ? hl.getType().getDisplayName() : "Unknown"),
                    Placeholder.of("world", hl.getWorldName()),
                    Placeholder.of("x", String.format(Locale.ROOT, "%.1f", hl.getX())),
                    Placeholder.of("y", String.format(Locale.ROOT, "%.1f", hl.getY())),
                    Placeholder.of("z", String.format(Locale.ROOT, "%.1f", hl.getZ()))
            );
        }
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
