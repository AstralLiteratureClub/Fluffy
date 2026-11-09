package bet.astral.fluffy.commands.commands;

import bet.astral.cloudplusplus.annotations.Cloud;
import bet.astral.fluffy.FluffyCommandRegisterer;
import bet.astral.fluffy.commands.FluffyCommand;
import bet.astral.fluffy.commands.arguments.StatisticParser;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.fluffy.statistic.Account;
import bet.astral.fluffy.statistic.Statistic;
import bet.astral.fluffy.statistic.Statistics;
import bet.astral.messenger.v2.placeholder.Placeholder;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderList;
import bet.astral.messenger.v2.translation.TranslationKey;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.bukkit.parser.OfflinePlayerParser;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.description.Description;
import org.incendo.cloud.paper.PaperCommandManager;
import org.incendo.cloud.parser.standard.EnumParser;
import org.incendo.cloud.parser.standard.IntegerParser;
import org.incendo.cloud.permission.Permission;

import java.util.Arrays;

@Cloud
public class StatsCommand extends FluffyCommand {
    public enum EditAction {
        ADD,
        REMOVE,
        RESET,
        SET
    }

    public StatsCommand(FluffyCommandRegisterer registerer, PaperCommandManager.Bootstrapped<CommandSender> commandManager) {
        super(registerer, commandManager);

        RegistrableCommand<? extends CommandSender> stats = command("stats", Translations.COMMAND_STATISTICS_DESCRIPTION,
                b -> b.permission(Permission.of("fluffy.statistics"))
                        .optional(OfflinePlayerParser.offlinePlayerComponent().name("who").description(description(Translations.COMMAND_STATISTICS_WHO_DESCRIPTION)))
                        .handler(this::handleView), "statistics");
        stats.register();

        command(stats, "edit", Description.of("Edit player statistics"),
                b -> b.permission(Permission.of("fluffy.statistics.edit"))
                        .required(OfflinePlayerParser.offlinePlayerComponent().name("user").description(Description.of("Target user to edit statistics of")))
                        .required(EnumParser.enumComponent(EditAction.class).name("action").description(Description.of("Action: add, remove, reset, or set")))
                        .required(StatisticParser.statisticComponent().name("statistic").description(Description.of("Statistic to edit")))
                        .optional(IntegerParser.<CommandSender>integerComponent().name("amount").description(Description.of("Amount for the action")))
                        .handler(this::handleEdit)
        ).register();
    }

    private void handleView(@NonNull CommandContext<? extends CommandSender> handler) {
        CommandSender sender = handler.sender();
        OfflinePlayer who = handler.<OfflinePlayer>optional("who").orElse(null);
        if (who == null) {
            if (sender instanceof Player player) {
                who = player;
            } else {
                sender.sendMessage(Component.text("You must specify a player when running from console: /stats <player>", NamedTextColor.RED));
                return;
            }
        }

        final OfflinePlayer target = who;
        PlaceholderList placeholders = new PlaceholderList();
        if (fluffy().getStatisticManager().get(target.getUniqueId()) == null) {
            sender.sendMessage(Component.text("Loading...", NamedTextColor.RED));
        }
        fluffy().getStatisticManager().load(target).thenRun(() -> {
            TranslationKey translationKey = Translations.COMMAND_STATISTICS_OTHER;
            if (sender instanceof Player player && target.getUniqueId().equals(player.getUniqueId())) {
                translationKey = Translations.COMMAND_STATISTICS_SELF;
            }

            Account account = fluffy().getStatisticManager().get(target.getUniqueId());
            if (account == null) {
                sender.sendMessage(Component.text("Could not load statistics for " + (target.getName() != null ? target.getName() : target.getUniqueId()), NamedTextColor.RED));
                return;
            }
            placeholders.add(Placeholder.of("player", target.getName() != null ? target.getName() : target.getUniqueId().toString()));
            placeholders.add(Placeholder.of("kills", account.getStatistic(Statistics.KILLS_GLOBAL) + account.getStatistic(Statistics.KILLS_TOTEM)));
            placeholders.add(Placeholder.of("kills_global", account.getStatistic(Statistics.KILLS_GLOBAL)));
            placeholders.add(Placeholder.of("deaths", account.getStatistic(Statistics.DEATHS_GLOBAL) + account.getStatistic(Statistics.DEATHS_TOTEM)));
            placeholders.add(Placeholder.of("killstreak", account.getStatistic(Statistics.STREAK_KILLS) + account.getStatistic(Statistics.STREAK_KILLS_TOTEM)));
            placeholders.add(Placeholder.of("deathstreak", account.getStatistic(Statistics.STREAK_DEATHS) + account.getStatistic(Statistics.STREAK_DEATHS_TOTEM)));
            placeholders.addAll(Arrays.stream(Statistics.values()).map(statistic -> Placeholder.of(statistic.getName(), account.getStatistic(statistic))).toList());

            if (sender instanceof Player player) {
                messenger.disablePrefixForNextParse().message(player, translationKey, placeholders);
            } else {
                sender.sendMessage(Component.text("Statistics for " + (target.getName() != null ? target.getName() : target.getUniqueId()) + ":", NamedTextColor.YELLOW));
                sender.sendMessage(Component.text(" Kills: " + (account.getStatistic(Statistics.KILLS_GLOBAL) + account.getStatistic(Statistics.KILLS_TOTEM)) + " (Global: " + account.getStatistic(Statistics.KILLS_GLOBAL) + ", Totem: " + account.getStatistic(Statistics.KILLS_TOTEM) + ")", NamedTextColor.GRAY));
                sender.sendMessage(Component.text(" Deaths: " + (account.getStatistic(Statistics.DEATHS_GLOBAL) + account.getStatistic(Statistics.DEATHS_TOTEM)) + " (Global: " + account.getStatistic(Statistics.DEATHS_GLOBAL) + ", Totem: " + account.getStatistic(Statistics.DEATHS_TOTEM) + ")", NamedTextColor.GRAY));
                sender.sendMessage(Component.text(" Killstreak: " + account.getStatistic(Statistics.STREAK_KILLS) + " (Highest: " + account.getStatistic(Statistics.STREAK_KILLS_HIGHEST) + ")", NamedTextColor.GRAY));
                sender.sendMessage(Component.text(" Deathstreak: " + account.getStatistic(Statistics.STREAK_DEATHS) + " (Highest: " + account.getStatistic(Statistics.STREAK_DEATHS_HIGHEST) + ")", NamedTextColor.GRAY));
                sender.sendMessage(Component.text(" Combat Logs: " + account.getStatistic(Statistics.COMBAT_LOGS), NamedTextColor.GRAY));
            }
        });
    }

    private void handleEdit(@NonNull CommandContext<? extends CommandSender> handler) {
        CommandSender sender = handler.sender();
        OfflinePlayer user = handler.get("user");
        EditAction action = handler.get("action");
        Statistic statistic = handler.get("statistic");
        int amount = handler.<Integer>optional("amount").orElse(0);

        if (action != EditAction.RESET && handler.optional("amount").isEmpty()) {
            sender.sendMessage(Component.text("You must specify an amount for action " + action.name().toLowerCase() + ".", NamedTextColor.RED));
            return;
        }

        if (amount < 0) {
            sender.sendMessage(Component.text("Amount must be a non-negative number.", NamedTextColor.RED));
            return;
        }

        fluffy().getStatisticManager().load(user).thenRun(() -> {
            Account account = fluffy().getStatisticManager().get(user.getUniqueId());
            if (account == null) {
                sender.sendMessage(Component.text("Could not load account for " + (user.getName() != null ? user.getName() : user.getUniqueId()), NamedTextColor.RED));
                return;
            }

            int previousValue = account.getStatistic(statistic);
            switch (action) {
                case ADD -> account.add(statistic, amount);
                case REMOVE -> account.remove(statistic, amount);
                case RESET -> account.reset(statistic);
                case SET -> account.set(statistic, amount);
            }

            account.save().thenRun(() -> {
                int newValue = account.getStatistic(statistic);
                String actionDesc = switch (action) {
                    case ADD -> "added " + amount + " to";
                    case REMOVE -> "removed " + amount + " from";
                    case RESET -> "reset";
                    case SET -> "set " + amount + " for";
                };
                sender.sendMessage(Component.text(
                        "Successfully " + actionDesc + " " + statistic.getName() + " for " +
                        (user.getName() != null ? user.getName() : user.getUniqueId()) +
                        " (" + previousValue + " -> " + newValue + ").",
                        NamedTextColor.GREEN
                ));
            });
        });
    }
}
