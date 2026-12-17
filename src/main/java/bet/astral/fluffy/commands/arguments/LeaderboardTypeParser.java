package bet.astral.fluffy.commands.arguments;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.api.leaderboard.LeaderboardType;
import bet.astral.fluffy.messenger.FluffyMessenger;
import bet.astral.messenger.v2.component.ComponentType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.component.CommandComponent;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.context.CommandInput;
import org.incendo.cloud.minecraft.extras.suggestion.ComponentTooltipSuggestion;
import org.incendo.cloud.parser.ArgumentParseResult;
import org.incendo.cloud.parser.ArgumentParser;
import org.incendo.cloud.parser.ParserDescriptor;
import org.incendo.cloud.suggestion.Suggestion;
import org.incendo.cloud.suggestion.SuggestionProvider;
import org.jetbrains.annotations.Contract;

import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class LeaderboardTypeParser<C> implements ArgumentParser<C, LeaderboardType>, SuggestionProvider<C> {

    @Contract(" -> new")
    public static <C> @NonNull ParserDescriptor<C, LeaderboardType> leaderboardTypeParser() {
        return ParserDescriptor.of(new LeaderboardTypeParser<>(), LeaderboardType.class);
    }

    public static <C> CommandComponent.@NonNull Builder<C, LeaderboardType> leaderboardTypeComponent() {
        return CommandComponent.<C, LeaderboardType>builder().parser(leaderboardTypeParser());
    }

    @Override
    public @NonNull ArgumentParseResult<@NonNull LeaderboardType> parse(@NonNull CommandContext<@NonNull C> commandContext, @NonNull CommandInput commandInput) {
        String input = commandInput.readString();
        LeaderboardType type = LeaderboardType.parse(input);
        if (type == null) {
            return ArgumentParseResult.failure(new IllegalArgumentException("Couldn't find leaderboard type for name " + input));
        }
        return ArgumentParseResult.success(type);
    }

    @Override
    public @NonNull CompletableFuture<? extends @NonNull Iterable<? extends @NonNull Suggestion>> suggestionsFuture(@NonNull CommandContext<C> context, @NonNull CommandInput input) {
        FluffyMessenger messenger = FluffyCombat.getPlugin(FluffyCombat.class).getMessenger();
        return CompletableFuture.supplyAsync(() -> Arrays.stream(LeaderboardType.values())
                .map(type -> {
                    Component label;
                    synchronized (messenger) {
                        label = messenger.disablePrefixForNextParse().parseComponent(type.getDisplayNameKey(), Locale.US, ComponentType.CHAT);
                    }
                    if (label == null) {
                        label = Component.text(type.getId());
                    }
                    return ComponentTooltipSuggestion.suggestion(type.getId(), label.colorIfAbsent(NamedTextColor.YELLOW));
                })
                .collect(Collectors.toList()));
    }
}
