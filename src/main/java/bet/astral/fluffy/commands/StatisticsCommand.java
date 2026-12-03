package bet.astral.fluffy.commands;

import bet.astral.cloudplusplus.annotations.Cloud;
import bet.astral.fluffy.FluffyCommandRegisterer;
import bet.astral.fluffy.commands.arguments.StatisticParser;
import bet.astral.fluffy.messenger.Translations;
import bet.astral.fluffy.api.statistic.StatisticAccount;
import bet.astral.fluffy.api.statistic.Statistic;
import bet.astral.fluffy.api.statistic.Statistics;
import bet.astral.messenger.v2.placeholder.Placeholder;
import bet.astral.messenger.v2.placeholder.collection.PlaceholderList;
import bet.astral.messenger.v2.translation.TranslationKey;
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
public class StatisticsCommand extends FluffyCommand {
    public enum EditAction {
        ADD,
        REMOVE,
        RESET,
        SET
    }

    public StatisticsCommand(FluffyCommandRegisterer registerer, PaperCommandManager.Bootstrapped<CommandSender> commandManager) {
        super(registerer, commandManager);

        RegistrableCommand<? extends CommandSender> stats = command("statistics", Translations.COMMAND_STATISTICS_DESCRIPTION,
                b -> b.permission(Permission.of("fluffy.statistics"))
                        .optional(OfflinePlayerParser.offlinePlayerComponent().name("who").description(description(Translations.COMMAND_STATISTICS_WHO_DESCRIPTION)))
                        .handler(this::handleView), "stats");
        stats.register();

        command("statistics", Description.of("Edit getPlayer statistics"),
                b -> b.literal("edit")
                        .permission(Permission.of("fluffy.statistics.edit"))
                        .required(OfflinePlayerParser.offlinePlayerComponent().name("user").description(Description.of("Target user to edit statistics of")))
                        .required(EnumParser.enumComponent(EditAction.class).name("action").description(Description.of("Action: add, remove, reset, or set")))
                        .required(StatisticParser.statisticComponent().name("statistic").description(Description.of("Statistic to edit")))
                        .optional(IntegerParser.<CommandSender>integerComponent().name("amount").description(Description.of("Amount for the action")))
                        .handler(this::handleEdit), "stats"
        ).register();
    }

    private void handleView(@NonNull CommandContext<? extends CommandSender> handler) {
        CommandSender sender = handler.sender();
        OfflinePlayer who = handler.<OfflinePlayer>optional("who").orElse(null);
        if (who == null) {
            if (sender instanceof Player player) {
                who = player;
            } else {
                messenger.message(sender, Translations.COMMAND_STATISTICS_SPECIFY_PLAYER);
                return;
            }
        }

        final OfflinePlayer target = who;
        PlaceholderList placeholders = new PlaceholderList();
        if (fluffy().getStatisticManager().get(target.getUniqueId()) == null) {
            messenger.message(sender, Translations.COMMAND_STATISTICS_LOADING);
        }
        fluffy().getStatisticManager().load(target).thenRun(() -> {
            TranslationKey translationKey = Translations.COMMAND_STATISTICS_OTHER;
            if (sender instanceof Player player && target.getUniqueId().equals(player.getUniqueId())) {
                translationKey = Translations.COMMAND_STATISTICS_SELF;
            }

            StatisticAccount statisticAccount = fluffy().getStatisticManager().get(target.getUniqueId());
            if (statisticAccount == null) {
                messenger.message(sender, Translations.COMMAND_STATISTICS_LOAD_FAILED,
                        Placeholder.of("player", target.getName() != null ? target.getName() : target.getUniqueId().toString()),
                        Placeholder.of("getPlayer", target.getName() != null ? target.getName() : target.getUniqueId().toString())
                );
                return;
            }
            placeholders.add(Placeholder.of("player", target.getName() != null ? target.getName() : target.getUniqueId().toString()));
            placeholders.add(Placeholder.of("getPlayer", target.getName() != null ? target.getName() : target.getUniqueId().toString()));
            placeholders.add(Placeholder.of("kills", statisticAccount.getStatistic(Statistics.KILLS_GLOBAL) + statisticAccount.getStatistic(Statistics.KILLS_TOTEM)));
            placeholders.add(Placeholder.of("kills_global", statisticAccount.getStatistic(Statistics.KILLS_GLOBAL)));
            placeholders.add(Placeholder.of("deaths", statisticAccount.getStatistic(Statistics.DEATHS_GLOBAL) + statisticAccount.getStatistic(Statistics.DEATHS_TOTEM)));
            placeholders.add(Placeholder.of("killstreak", statisticAccount.getStatistic(Statistics.STREAK_KILLS) + statisticAccount.getStatistic(Statistics.STREAK_KILLS_TOTEM)));
            placeholders.add(Placeholder.of("deathstreak", statisticAccount.getStatistic(Statistics.STREAK_DEATHS) + statisticAccount.getStatistic(Statistics.STREAK_DEATHS_TOTEM)));
            placeholders.addAll(Arrays.stream(Statistics.values()).map(statistic -> Placeholder.of(statistic.getName(), statisticAccount.getStatistic(statistic))).toList());

            messenger.disablePrefixForNextParse().message(sender, translationKey, placeholders);
        });
    }

    private void handleEdit(@NonNull CommandContext<? extends CommandSender> handler) {
        CommandSender sender = handler.sender();
        OfflinePlayer user = handler.get("user");
        EditAction action = handler.get("action");
        Statistic statistic = handler.get("statistic");
        int amount = handler.<Integer>optional("amount").orElse(0);

        if (action != EditAction.RESET && handler.optional("amount").isEmpty()) {
            messenger.message(sender, Translations.COMMAND_STATISTICS_EDIT_SPECIFY_AMOUNT,
                    Placeholder.of("action", action.name().toLowerCase())
            );
            return;
        }

        if (amount < 0) {
            messenger.message(sender, Translations.COMMAND_STATISTICS_EDIT_AMOUNT_NON_NEGATIVE);
            return;
        }

        fluffy().getStatisticManager().load(user).thenRun(() -> {
            StatisticAccount statisticAccount = fluffy().getStatisticManager().get(user.getUniqueId());
            if (statisticAccount == null) {
                messenger.message(sender, Translations.COMMAND_STATISTICS_LOAD_FAILED,
                        Placeholder.of("player", user.getName() != null ? user.getName() : user.getUniqueId().toString()),
                        Placeholder.of("getPlayer", user.getName() != null ? user.getName() : user.getUniqueId().toString())
                );
                return;
            }

            int previousValue = statisticAccount.getStatistic(statistic);
            switch (action) {
                case ADD -> statisticAccount.add(statistic, amount);
                case REMOVE -> statisticAccount.remove(statistic, amount);
                case RESET -> statisticAccount.reset(statistic);
                case SET -> statisticAccount.set(statistic, amount);
            }

            statisticAccount.save().thenRun(() -> {
                int newValue = statisticAccount.getStatistic(statistic);
                String actionDesc = switch (action) {
                    case ADD -> "added " + amount + " to";
                    case REMOVE -> "removed " + amount + " from";
                    case RESET -> "reset";
                    case SET -> "set " + amount + " for";
                };
                messenger.message(sender, Translations.COMMAND_STATISTICS_EDIT_SUCCESS,
                        Placeholder.of("action", actionDesc),
                        Placeholder.of("statistic", statistic.getName()),
                        Placeholder.of("player", user.getName() != null ? user.getName() : user.getUniqueId().toString()),
                        Placeholder.of("getPlayer", user.getName() != null ? user.getName() : user.getUniqueId().toString()),
                        Placeholder.of("old_value", String.valueOf(previousValue)),
                        Placeholder.of("new_value", String.valueOf(newValue))
                );
            });
        });
    }
}
