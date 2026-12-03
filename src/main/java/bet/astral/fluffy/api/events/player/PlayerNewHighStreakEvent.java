package bet.astral.fluffy.api.events.player;

import bet.astral.fluffy.api.statistic.StatisticAccount;
import bet.astral.fluffy.api.statistic.Statistic;
import lombok.Getter;
import org.bukkit.OfflinePlayer;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

@Getter
public class PlayerNewHighStreakEvent extends Event {
    private static final HandlerList HANDLER_LIST = new HandlerList();
    private final OfflinePlayer player;
    private final StatisticAccount statisticAccount;
    private final Statistic streak;
    private final Statistic highestStreak;
    private final int value;


    public PlayerNewHighStreakEvent(OfflinePlayer player, StatisticAccount statisticAccount, Statistic streak, Statistic highestStreak) {
        this.player = player;
        this.statisticAccount = statisticAccount;
        this.streak = streak;
        this.highestStreak = highestStreak;
        this.value = statisticAccount.getStatistic(highestStreak);
    }

    public static HandlerList getHandlerList(){
        return HANDLER_LIST;
    }
    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLER_LIST;
    }
}
